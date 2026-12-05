package com.burge.flowery.ability;

import com.burge.flowery.network.FloweryNetwork;
import com.burge.flowery.voice.VoicePlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * The Omega Flowery button. It lifts the player off the ground, talks them through the power up
 * line by line, and turns them into Omega Flowery on the "OMEGA FLOWERY" line. After that the form
 * burns one experience level every five seconds, and the Fast Run button turns it off again.
 */
public final class OmegaFlowery {
    /** Experience levels needed before the power up will start. */
    public static final int MIN_LEVEL = 25;

    /** The lines heard while the player powers up, in the order they are spoken. */
    public static final String[] LINES = {
            "lend_me_your_power",
            "with_your_powers_combined",
            "powering_up",
            "omega_flowery"
    };

    /** Ticks between one line and the next. */
    private static final int LINE_GAP = 35;
    /** Ticks spent rising off the ground before hovering in place. */
    private static final int RISE_TICKS = 20;
    private static final double RISE_SPEED = 0.11;

    /** One experience level is burned every five seconds. */
    private static final int TICKS_PER_LEVEL = 100;

    /** How often the client is reminded that Omega Flowery is still running. */
    private static final int SYNC_INTERVAL = 20;

    private OmegaFlowery() {
    }

    /** Whether this player has the levels to pay for the form. */
    public static boolean canStart(ServerPlayer player) {
        return player.isCreative() || player.experienceLevel >= MIN_LEVEL;
    }

    /** The Omega button: starts the power up, and turns the form off while it is running. */
    public static void toggle(ServerPlayer player) {
        FloweryPlayerState state = FloweryPlayerState.get(player);
        if (state.omega) {
            end(player, state);
            return;
        }
        if (state.omegaSequence > 0) {
            cancel(player, state);
            return;
        }
        start(player);
    }

    /** The button: lifts the player up and starts the power-up lines. */
    public static void start(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        if (state.omega || state.omegaSequence > 0 || !canStart(player)) {
            return;
        }

        // Nothing else may be running while the player hangs in the air.
        state.jaronaCharge = 0;
        state.jaronaDash = 0;
        state.kidding = false;
        state.kiddingTarget = null;
        state.jaronaAnchor = null;
        state.pummelTicks = 0;
        state.pummelTarget = null;
        state.fastRun = false;

        state.omegaSequenceTotal = LINE_GAP * (LINES.length - 1) + 1;
        state.omegaSequence = state.omegaSequenceTotal;
        state.omegaStep = 0;

        player.setSprinting(false);
        player.setNoGravity(true);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        FloweryAbilities.setFrozen(player, true);
        FloweryAbilities.applySpeed(player, state);

        VoicePlayer.play(player, LINES[0]);
    }

    public static void tick(ServerPlayer player, FloweryPlayerState state) {
        if (state.omegaSequence > 0) {
            tickSequence(player, state);
            return;
        }
        if (!state.omega) {
            return;
        }
        if (!player.isAlive()) {
            end(player, state);
            return;
        }

        state.omegaTicks++;

        if (!player.isCreative()) {
            if (player.experienceLevel <= 0) {
                end(player, state);
                return;
            }
            state.omegaLevelTicks++;
            if (state.omegaLevelTicks >= TICKS_PER_LEVEL) {
                state.omegaLevelTicks = 0;
                player.giveExperienceLevels(-1);
                if (player.experienceLevel <= 0) {
                    end(player, state);
                    return;
                }
            }
        }

        if (state.omegaTicks % SYNC_INTERVAL == 0) {
            // Keep the client told, so the song and the skin survive a respawn or a reload.
            state.sentFlags = FloweryAbilities.flagsOf(state);
            FloweryNetwork.sendFlags(player, state.sentFlags);
        }
    }

    /** Holds the player in the air and plays each line of the power up as it comes due. */
    private static void tickSequence(ServerPlayer player, FloweryPlayerState state) {
        int elapsed = state.omegaSequenceTotal - state.omegaSequence;
        state.omegaSequence--;

        if (!player.isAlive() || player.isSpectator()) {
            cancel(player, state);
            return;
        }

        // Rise for a moment, then hang exactly where they stopped.
        double lift = elapsed < RISE_TICKS ? RISE_SPEED : 0.0;
        player.setDeltaMovement(0.0, lift, 0.0);
        player.hurtMarked = true;
        player.resetFallDistance();

        ServerLevel level = player.serverLevel();
        if (elapsed % 4 == 0) {
            level.sendParticles(ParticleTypes.END_ROD,
                    player.getX(), player.getY() + 0.4, player.getZ(), 4, 0.45, 0.1, 0.45, 0.02);
            level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                    player.getX(), player.getY() + 1.2, player.getZ(), 6, 0.6, 0.5, 0.6, 0.03);
        }

        int step = Math.min(elapsed / LINE_GAP, LINES.length - 1);
        while (state.omegaStep < step) {
            state.omegaStep++;
            VoicePlayer.play(player, LINES[state.omegaStep]);
            if (state.omegaStep == LINES.length - 1) {
                // The "OMEGA FLOWERY" line and the transformation land together.
                activate(player, state);
                return;
            }
        }

        if (state.omegaSequence <= 0) {
            // The timing ran out without reaching the last line; never leave the player hanging.
            cancel(player, state);
        }
    }

    private static void activate(ServerPlayer player, FloweryPlayerState state) {
        state.omegaSequence = 0;
        state.omegaSequenceTotal = 0;
        state.omegaStep = 0;
        state.omega = true;
        state.omegaTicks = 0;
        state.omegaLevelTicks = 0;
        state.jaronaReadyAt = 0;

        player.setNoGravity(false);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        FloweryAbilities.setFrozen(player, false);
        FloweryAbilities.applySpeed(player, state);
        FloweryAbilities.syncFlags(player, state);

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.EXPLOSION,
                player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.0, player.getZ(), 60, 1.4, 1.4, 1.4, 0.15);
    }

    /** Stops a power up that is still running, putting the player back on their feet. */
    private static void cancel(ServerPlayer player, FloweryPlayerState state) {
        if (state.omegaSequence <= 0) {
            return;
        }
        state.omegaSequence = 0;
        state.omegaSequenceTotal = 0;
        state.omegaStep = 0;

        player.setNoGravity(false);
        FloweryAbilities.setFrozen(player, false);
        FloweryAbilities.applySpeed(player, state);
    }

    public static void end(ServerPlayer player, FloweryPlayerState state) {
        cancel(player, state);
        if (!state.omega) {
            return;
        }

        state.omega = false;
        state.omegaTicks = 0;
        state.omegaLevelTicks = 0;
        FloweryAbilities.syncFlags(player, state);
        FloweryAbilities.applySpeed(player, state);

        // Flight belongs to Omega Flowery; without it Jarona goes back to charging up and bouncing.
        if (state.flying) {
            FloweryAbilities.setFlight(player, state, false);
        }
    }
}
