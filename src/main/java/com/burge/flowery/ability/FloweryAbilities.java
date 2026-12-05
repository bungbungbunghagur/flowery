package com.burge.flowery.ability;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.entity.PrismLeaf;
import com.burge.flowery.network.FloweryNetwork;
import com.burge.flowery.network.PlayerFlagsPayload;
import com.burge.flowery.voice.VoicePlayer;
import com.burge.flowery.voice.Voiceblips;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Every Flowery move the player can use: Jarona, Ja Kidding, Mysterious Wind, Fast Run, Flying and
 * Ja-Pummel, plus the defence buff that comes with wearing the flower.
 */
@EventBusSubscriber(modid = FloweryMod.MODID)
public final class FloweryAbilities {
    public static final int JARONA_COOLDOWN = 20;
    /** A fifth of a second of charging up before the dash. */
    public static final int JARONA_CHARGE = 4;
    public static final int JARONA_DASH_TICKS = 10;
    public static final int WIND_COOLDOWN = 200;
    /** Ticks of immunity a move leaves behind once it is over. */
    public static final int GRACE_TICKS = 20;

    private static final String[] JARONA_LINES = {"jarona1", "jarona2", "jarona3", "jarona4"};

    private static final double JARONA_SPEED = 2.1;
    private static final double JARONA_FLY_SPEED = 2.7;
    private static final float JARONA_DAMAGE = 9.0F;
    private static final float JARONA_OMEGA_DAMAGE = 14.0F;

    private static final float NORMAL_ARMOR = 6.0F;
    private static final float OMEGA_ARMOR = 14.0F;

    /** Extra walking speed Fast Run gives. */
    private static final double FAST_RUN_SPEED = 1.75;
    /** Fast Run with the sprint key held down runs faster still. */
    private static final double FAST_RUN_SPRINT_SPEED = 2.3;
    /** Omega Flowery outruns Fast Run itself. */
    private static final double OMEGA_SPEED = 2.5;

    private static final float FLY_SPEED = 0.05F;
    private static final float OMEGA_FLY_SPEED = 0.11F;

    private static final int PUMMEL_WINDOW = 80;
    private static final int PUMMEL_HITS = 8;
    /** How far away Ja-Pummel can pick a mob out. */
    private static final double PUMMEL_REACH = 32.0;
    private static final int PUMMEL_HIT_DELAY = 3;
    private static final int PUMMEL_APPROACH = 12;

    /** How far ahead of a Ja Kidding dash a mob is looked for. */
    private static final double KIDDING_REACH = 14.0;
    /** How close a Ja Kidding dash gets before it pulls up. */
    private static final double KIDDING_GAP = 1.6;

    /** How many leaves one Prism Blow throws, laid out as a fan of {@link #PRISM_COLUMNS} by three. */
    private static final int PRISM_LEAVES = 15;
    private static final int PRISM_COLUMNS = 5;
    /** Degrees between two neighbouring leaves of the fan. */
    private static final double PRISM_HORIZONTAL = 7.0;
    private static final double PRISM_VERTICAL = 9.0;
    private static final float PRISM_SPEED = 1.6F;
    public static final int PRISM_COOLDOWN = 25;

    private static final ResourceLocation FAST_RUN_ID =
            ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "fast_run");
    private static final ResourceLocation DEFENSE_ID =
            ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "defense");
    private static final ResourceLocation CHARGE_ID =
            ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "jarona_charge");

    private FloweryAbilities() {
    }

    /* ------------------------------------------------------------------- tick */

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        if (state.graceTicks > 0) {
            state.graceTicks--;
        }
        tickJarona(player, state);
        tickFastRun(player, state);
        tickFly(player, state);
        tickPummel(player, state);
        Voiceblips.tick(player, state);
        OmegaFlowery.tick(player, state);
        applyDefense(player, state);
        applySpeed(player, state);
        syncFlags(player, state);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            reset(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        // Flight is stored in the player file, so make sure nobody keeps it from a previous session.
        if (event.getEntity() instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            Abilities abilities = player.getAbilities();
            if (abilities.mayfly) {
                abilities.mayfly = false;
                abilities.flying = false;
                abilities.setFlyingSpeed(FLY_SPEED);
                player.onUpdateAbilities();
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            reset(player);
        }
        if (event.getOriginal() instanceof ServerPlayer original) {
            FloweryPlayerState.remove(original);
        }
    }

    /** Drops every buff the mod handed out, used on logout, respawn and death. */
    public static void reset(ServerPlayer player) {
        FloweryPlayerState state = FloweryPlayerState.get(player);
        OmegaFlowery.end(player, state);
        if (state.flying) {
            setFlight(player, state, false);
        }
        state.fastRun = false;
        state.platforms = true;
        state.jaronaCharge = 0;
        state.jaronaDash = 0;
        state.jaronaAnchor = null;
        state.kidding = false;
        state.kiddingTarget = null;
        state.graceTicks = 0;
        state.blips = 0;
        state.blipCooldown = 0;
        state.lastBlip = -1;
        state.prismReadyAt = 0;
        player.setNoGravity(false);
        setFrozen(player, false);
        if (state.pummelTarget != null) {
            if (player.serverLevel().getEntity(state.pummelTarget) instanceof LivingEntity target) {
                target.setNoGravity(false);
            }
        }
        state.pummelTicks = 0;
        state.pummelTarget = null;

        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(FAST_RUN_ID);
        }
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(DEFENSE_ID);
        }
        FloweryNetwork.sendFlags(player, 0);
        FloweryPlayerState.remove(player);
    }

    /* ----------------------------------------------------------------- Jarona */

    public static void jarona(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        long now = player.serverLevel().getGameTime();
        if (now < state.jaronaReadyAt || state.jaronaCharge > 0 || state.jaronaDash > 0
                || state.omegaSequence > 0) {
            return;
        }

        state.kidding = false;
        state.kiddingTarget = null;

        // Only Omega Flowery dashes straight through mobs. Normal Flowery always does the grounded
        // Jarona, even in the air, and goes back to flying once it has bounced off them.
        boolean through = state.omega;
        if (through && isFlying(player, state)) {
            // A flying Omega Jarona is instant and passes through whatever it hits.
            startDash(player, state, true);
            return;
        }

        // Half a second of charging up, hanging exactly where the player stood.
        state.jaronaCharge = JARONA_CHARGE;
        state.jaronaThrough = through;
        state.jaronaAnchor = player.position();
        player.setSprinting(false);
        player.setNoGravity(true);
        setFrozen(player, true);
        freeze(player, state);
    }

    /* -------------------------------------------------------------- Ja Kidding */

    /**
     * Jarona, but it pulls up instead of connecting: it halts just short of a mob in front of the
     * player, or, with nothing in front of them, stops dead in the air and throws them backwards.
     */
    public static void jaKidding(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        long now = player.serverLevel().getGameTime();
        if (now < state.jaronaReadyAt || state.jaronaCharge > 0 || state.jaronaDash > 0
                || state.omegaSequence > 0) {
            return;
        }

        state.jaronaAnchor = player.position();
        state.jaronaThrough = false;
        player.setSprinting(false);
        player.setNoGravity(true);
        setFrozen(player, true);

        if (isFlying(player, state)) {
            // Already off the ground: skip the charge and get straight to it.
            startKidding(player, state);
        } else {
            state.kidding = true;
            state.kiddingTarget = null;
            state.jaronaCharge = JARONA_CHARGE;
            freeze(player, state);
        }
    }

    private static void startKidding(ServerPlayer player, FloweryPlayerState state) {
        ServerLevel level = player.serverLevel();
        Vec3 direction = horizontal(player.getLookAngle());
        LivingEntity target = findAhead(player, direction);

        state.kidding = true;
        state.kiddingTarget = target == null ? null : target.getUUID();
        state.jaronaThrough = false;
        state.jaronaDirection = direction;
        state.jaronaDash = JARONA_DASH_TICKS;
        state.jaronaHits.clear();
        state.jaronaReadyAt = level.getGameTime() + JARONA_COOLDOWN;

        player.setNoGravity(false);
        setFrozen(player, false);
        state.jaronaAnchor = null;
        player.setDeltaMovement(direction.x * JARONA_SPEED, 0.0, direction.z * JARONA_SPEED);
        player.hurtMarked = true;
        player.resetFallDistance();

        level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 0.9, player.getZ(), 18, 0.4, 0.5, 0.4, 0.04);
        level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.45F);
    }

    /** Watches a Ja Kidding dash and pulls it up short of the mob, or when it runs out of room. */
    private static void tickKidding(ServerPlayer player, FloweryPlayerState state) {
        LivingEntity target = state.kiddingTarget == null ? null
                : player.serverLevel().getEntity(state.kiddingTarget) instanceof LivingEntity living ? living : null;

        boolean reachedMob = false;
        if (target != null && target.isAlive()) {
            if (gapTo(player, target) > KIDDING_GAP) {
                if (state.jaronaDash > 0) {
                    return;
                }
            }
            reachedMob = true;
        } else if (state.jaronaDash > 0) {
            // Nothing ahead: fly on and stop out in the air.
            return;
        }

        stopKidding(player, state, reachedMob);
    }

    private static void stopKidding(ServerPlayer player, FloweryPlayerState state, boolean reachedMob) {
        ServerLevel level = player.serverLevel();
        double push = reachedMob ? -0.3 : -1.3;
        double lift = reachedMob ? 0.32 : 0.5;

        state.kidding = false;
        state.kiddingTarget = null;
        state.jaronaDash = 0;
        state.graceTicks = GRACE_TICKS;

        player.setNoGravity(false);
        player.setDeltaMovement(state.jaronaDirection.x * push, lift, state.jaronaDirection.z * push);
        player.hurtMarked = true;
        player.resetFallDistance();

        VoicePlayer.play(player, "ja_kidding");

        level.sendParticles(ParticleTypes.SMOKE,
                player.getX(), player.getY() + 0.8, player.getZ(), 18, 0.4, 0.4, 0.4, 0.02);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.5, 0.5, 0.04);
    }

    /** The nearest mob in the way of a dash, or null when the player has an open run. */
    private static LivingEntity findAhead(ServerPlayer player, Vec3 direction) {
        LivingEntity best = null;
        double bestDistance = KIDDING_REACH;

        for (LivingEntity mob : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(KIDDING_REACH),
                entity -> entity != player && entity.isAlive() && !(entity instanceof Player))) {
            Vec3 offset = new Vec3(mob.getX() - player.getX(), 0.0, mob.getZ() - player.getZ());
            double distance = offset.length();
            if (distance < 0.5 || distance > bestDistance) {
                continue;
            }
            if (offset.normalize().dot(direction) < 0.55) {
                // Off to the side or behind; not something to stop for.
                continue;
            }
            bestDistance = distance;
            best = mob;
        }
        return best;
    }

    private static double gapTo(ServerPlayer player, LivingEntity target) {
        return Math.sqrt(target.distanceToSqr(player)) - (target.getBbWidth() + player.getBbWidth()) * 0.5;
    }

    /* ----------------------------------------------------------------- Jarona */

    private static void tickJarona(ServerPlayer player, FloweryPlayerState state) {
        if (state.jaronaCharge > 0) {
            state.jaronaCharge--;
            freeze(player, state);
            if (state.jaronaCharge % 2 == 0) {
                player.serverLevel().sendParticles(ParticleTypes.CHERRY_LEAVES,
                        player.getX(), player.getY() + 0.9, player.getZ(), 6, 0.35, 0.5, 0.35, 0.01);
            }
            if (state.jaronaCharge == 0) {
                player.setNoGravity(false);
                if (state.kidding) {
                    startKidding(player, state);
                } else {
                    startDash(player, state, state.omega);
                }
            }
            return;
        }

        if (state.jaronaDash <= 0) {
            return;
        }

        state.jaronaDash--;
        if (state.jaronaDash <= 0) {
            // The landing after a dash is still part of the move.
            state.graceTicks = GRACE_TICKS;
        }
        Vec3 direction = state.jaronaDirection;
        double speed = state.jaronaThrough ? JARONA_FLY_SPEED : JARONA_SPEED;
        player.setDeltaMovement(direction.x * speed, 0.0, direction.z * speed);
        player.hurtMarked = true;
        player.resetFallDistance();

        if (state.kidding) {
            tickKidding(player, state);
        } else {
            hitDuringDash(player, state);
        }
    }

    /** Takes away all walking speed for the charge up, so the player cannot step out of it. */
    public static void setFrozen(ServerPlayer player, boolean frozen) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(CHARGE_ID);
        if (frozen) {
            speed.addTransientModifier(new AttributeModifier(CHARGE_ID, -1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Holds the player exactly where they were, in the air or on the ground, while Jarona charges. */
    private static void freeze(ServerPlayer player, FloweryPlayerState state) {
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();

        Vec3 anchor = state.jaronaAnchor;
        if (anchor != null && player.position().distanceToSqr(anchor) > 0.04) {
            player.teleportTo(anchor.x, anchor.y, anchor.z);
        }
    }

    private static void startDash(ServerPlayer player, FloweryPlayerState state, boolean through) {
        ServerLevel level = player.serverLevel();
        Vec3 direction = horizontal(player.getLookAngle());
        double speed = through ? JARONA_FLY_SPEED : JARONA_SPEED;

        player.setNoGravity(false);
        setFrozen(player, false);
        state.jaronaAnchor = null;
        player.setDeltaMovement(direction.x * speed, 0.0, direction.z * speed);
        player.hurtMarked = true;
        player.resetFallDistance();

        state.jaronaDash = JARONA_DASH_TICKS;
        state.jaronaThrough = through;
        state.jaronaDirection = direction;
        state.jaronaHits.clear();
        state.jaronaReadyAt = level.getGameTime() + JARONA_COOLDOWN;

        if (!through) {
            level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                    player.getX(), player.getY() + 0.9, player.getZ(), 18, 0.4, 0.5, 0.4, 0.04);
            level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.45F);
        }

        VoicePlayer.play(player, JARONA_LINES[ThreadLocalRandom.current().nextInt(JARONA_LINES.length)]);
    }

    private static Vec3 horizontal(Vec3 look) {
        Vec3 direction = new Vec3(look.x, 0.0, look.z);
        if (direction.lengthSqr() < 1.0E-4) {
            return new Vec3(0.0, 0.0, -1.0);
        }
        return direction.normalize();
    }

    /** Turns a look direction by a few degrees to the side and up or down, for one leaf of the fan. */
    private static Vec3 fan(Vec3 look, double yawDegrees, double pitchDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        Vec3 turned = new Vec3(look.x * cos - look.z * sin, look.y, look.x * sin + look.z * cos);

        Vec3 right = turned.cross(new Vec3(0.0, 1.0, 0.0));
        if (right.lengthSqr() < 1.0E-6) {
            right = new Vec3(1.0, 0.0, 0.0);
        }
        right = right.normalize();

        // Rodrigues: swing the direction around the sideways axis by the pitch of this leaf.
        double pitch = Math.toRadians(pitchDegrees);
        double p = Math.cos(pitch);
        double s = Math.sin(pitch);
        Vec3 swung = turned.scale(p)
                .add(right.cross(turned).scale(s))
                .add(right.scale(right.dot(turned) * (1.0 - p)));
        return swung.normalize();
    }

    private static void hitDuringDash(ServerPlayer player, FloweryPlayerState state) {
        ServerLevel level = player.serverLevel();
        float damage = state.omega ? JARONA_OMEGA_DAMAGE : JARONA_DAMAGE;

        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(1.0),
                entity -> entity != player && entity.isAlive() && !(entity instanceof Player));

        for (LivingEntity victim : victims) {
            if (!state.jaronaHits.add(victim.getUUID())) {
                continue;
            }

            boolean hurt = victim.hurt(FloweryDamage.jarona(level, player), damage);
            level.sendParticles(ParticleTypes.CRIT,
                    victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(),
                    14, 0.35, 0.4, 0.35, 0.25);

            Vec3 push = state.jaronaDirection.scale(0.7);
            victim.push(push.x, 0.35, push.z);
            victim.hurtMarked = true;

            if (!state.jaronaThrough && hurt) {
                Vec3 bounce = player.position().subtract(victim.position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.75);
                player.setDeltaMovement(bounce.x, 0.6, bounce.z);
                player.hurtMarked = true;
                player.resetFallDistance();
                state.jaronaDash = 0;
                state.graceTicks = GRACE_TICKS;
                if (state.flying) {
                    // Bounced off the mob mid-air: straight back into the flying state.
                    setFlight(player, state, true);
                }
                level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                        player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.4, 0.4, 0.4, 0.05);
                return;
            }
        }
    }

    /* -------------------------------------------------------- Mysterious Wind */

    public static void mysteriousWind(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now < state.windReadyAt) {
            return;
        }
        state.windReadyAt = now + WIND_COOLDOWN;

        VoicePlayer.play(player, "mysterious_wind");

        level.sendParticles(ParticleTypes.CLOUD,
                player.getX(), player.getY() + 1.0, player.getZ(), 60, 4.0, 1.2, 4.0, 0.35);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.0, player.getZ(), 40, 4.5, 1.5, 4.5, 0.25);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                player.getX(), player.getY() + 1.0, player.getZ(), 8, 2.5, 0.4, 2.5, 0.0);

        List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(12.0),
                entity -> entity != player && entity.isAlive() && !(entity instanceof Player));

        for (LivingEntity mob : mobs) {
            mob.hurt(FloweryDamage.mysteriousWind(level, player), 4.0F);
            Vec3 away = mob.position().subtract(player.position());
            away = new Vec3(away.x, 0.0, away.z).normalize();
            double strength = 1.6 + player.getRandom().nextDouble() * 0.8;
            mob.push(away.x * strength, 0.55, away.z * strength);
            mob.hurtMarked = true;
            mob.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 26, 2, false, false, false));
            mob.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false, false));
        }
    }

    /* --------------------------------------------------------------- Prism Blow */

    /**
     * Throws a fan of cherry leaves that cut through everything in their way and vanish ten blocks
     * out, however far that is in any direction.
     */
    public static void prismBlow(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (now < state.prismReadyAt || state.omegaSequence > 0) {
            return;
        }
        state.prismReadyAt = now + PRISM_COOLDOWN;

        Vec3 look = player.getLookAngle();
        Vec3 origin = player.getEyePosition().subtract(0.0, 0.15, 0.0);
        for (int i = 0; i < PRISM_LEAVES; i++) {
            double yaw = (i % PRISM_COLUMNS - (PRISM_COLUMNS - 1) / 2.0) * PRISM_HORIZONTAL;
            double pitch = (i / PRISM_COLUMNS - 1) * PRISM_VERTICAL;
            Vec3 direction = fan(look, yaw, pitch);

            PrismLeaf leaf = new PrismLeaf(level, player);
            leaf.setPos(origin.x + direction.x * 0.6, origin.y + direction.y * 0.6, origin.z + direction.z * 0.6);
            leaf.shoot(direction.x, direction.y, direction.z, PRISM_SPEED, 0.0F);
            level.addFreshEntity(leaf);
        }

        VoicePlayer.play(player, "prism_blow");
        level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.7F);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.5, 0.5, 0.5, 0.06);
    }

    /* ----------------------------------------------------------------- Fast Run */

    public static void toggleFastRun(ServerPlayer player) {
        if (!player.isAlive()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        state.fastRun = !state.fastRun;
        applySpeed(player, state);
    }

    /** Turns the sunflower plates Fast Run leaves behind on and off. */
    public static void togglePlatforms(ServerPlayer player) {
        if (!player.isAlive()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        state.platforms = !state.platforms;
    }

    /**
     * Gives the Fast Run speed boost while Fast Run is on, and hands Omega Flowery its own, faster
     * speed for as long as the form lasts.
     */
    public static void applySpeed(ServerPlayer player, FloweryPlayerState state) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }

        // No speed boost while Jarona is charging: its freeze modifier would cancel it out and leave
        // the player walking around during the charge up.
        boolean boosted = (state.fastRun || state.omega)
                && state.jaronaCharge <= 0
                && state.omegaSequence <= 0;
        double amount = state.omega ? OMEGA_SPEED
                : player.isSprinting() ? FAST_RUN_SPRINT_SPEED : FAST_RUN_SPEED;

        AttributeModifier existing = speed.getModifier(FAST_RUN_ID);
        if (!boosted) {
            if (existing != null) {
                speed.removeModifier(FAST_RUN_ID);
            }
            return;
        }
        if (existing != null && existing.amount() == amount) {
            return;
        }
        if (existing != null) {
            speed.removeModifier(FAST_RUN_ID);
        }
        speed.addTransientModifier(new AttributeModifier(FAST_RUN_ID, amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void tickFastRun(ServerPlayer player, FloweryPlayerState state) {
        if (!state.fastRun || state.jaronaCharge > 0 || state.omegaSequence > 0) {
            return;
        }
        if (player.isCreative() || player.isSpectator() || player.isPassenger()) {
            return;
        }
        if (isFlying(player, state) || player.onClimbable() || player.isFallFlying()) {
            return;
        }

        player.resetFallDistance();
        if (!state.platforms) {
            return;
        }

        // Water is treated as ground: the plates go on the surface and carry the run across it.
        if (player.isInWater()) {
            FlowerPlatforms.runOnWater(player);
            return;
        }

        // Laid on the ground too, so running up to a drop bridges it instead of dropping the player
        // onto a plate that appears a tick too late under their feet.
        FlowerPlatforms.place(player);
    }

    /* -------------------------------------------------------------------- Fly */

    public static void toggleFly(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        if (player.isCreative() || state.omegaSequence > 0) {
            return;
        }

        // Armour no longer weighs the player down: the flower carries them whatever they are wearing.
        boolean enable = !(state.flying && player.getAbilities().mayfly);
        setFlight(player, state, enable);
    }

    private static void tickFly(ServerPlayer player, FloweryPlayerState state) {
        if (!state.flying) {
            return;
        }

        if (player.isCreative() || player.isSpectator()) {
            state.flying = false;
            return;
        }

        float speed = state.omega ? OMEGA_FLY_SPEED : FLY_SPEED;
        if (player.getAbilities().getFlyingSpeed() != speed) {
            player.getAbilities().setFlyingSpeed(speed);
            player.onUpdateAbilities();
        }
    }

    public static void setFlight(ServerPlayer player, FloweryPlayerState state, boolean enable) {
        Abilities abilities = player.getAbilities();
        state.flying = enable;
        abilities.mayfly = enable;
        abilities.flying = enable;
        abilities.setFlyingSpeed(enable && state.omega ? OMEGA_FLY_SPEED : FLY_SPEED);
        player.onUpdateAbilities();
    }

    /* --------------------------------------------------------------- Ja-Pummel */

    public static void jaPummel(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.get(player);
        if (state.pummelTicks > 0 || state.omegaSequence > 0) {
            return;
        }

        LivingEntity target = findTarget(player, state);
        if (target == null) {
            return;
        }

        state.pummelTarget = target.getUUID();
        state.pummelTicks = PUMMEL_WINDOW;
        state.pummelHits = 0;
        state.pummelDelay = 0;

        Vec3 aim = target.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize().scale(1.9);
        player.setDeltaMovement(aim.x, Math.max(aim.y, 0.18), aim.z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    private static void tickPummel(ServerPlayer player, FloweryPlayerState state) {
        if (state.pummelTicks <= 0) {
            return;
        }

        state.pummelTicks--;
        ServerLevel level = player.serverLevel();
        LivingEntity target = state.pummelTarget == null ? null : level.getEntity(state.pummelTarget) instanceof LivingEntity living ? living : null;

        if (state.pummelTicks <= 0) {
            // Ran out of time: let the mob go again.
            finishPummel(state, level);
            return;
        }

        if (target == null || !target.isAlive() || state.pummelHits >= PUMMEL_HITS
                || target.distanceTo(player) > PUMMEL_REACH) {
            finishPummel(state, level);
            return;
        }

        // Hold the mob still, so its own knockback cannot carry it out of the combo.
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        target.setNoGravity(true);

        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;

        if (state.pummelHits == 0 && player.distanceTo(target) > 4.0
                && state.pummelTicks > PUMMEL_WINDOW - PUMMEL_APPROACH) {
            // Still flying in at the mob.
            Vec3 aim = target.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize().scale(1.9);
            player.setDeltaMovement(aim.x, Math.max(aim.y, 0.18), aim.z);
            player.hurtMarked = true;
            return;
        }

        if (state.pummelDelay > 0) {
            state.pummelDelay--;
            return;
        }
        state.pummelDelay = PUMMEL_HIT_DELAY;
        state.pummelHits++;

        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double radius = Math.max(target.getBbWidth(), 0.6) + 0.45;
        double x = target.getX() + Math.cos(angle) * radius;
        double z = target.getZ() + Math.sin(angle) * radius;
        double y = target.getY() + Math.min(target.getBbHeight() * 0.5, 1.0) - 0.45;
        player.teleportTo(x, y, z);
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                target.getBoundingBox().getCenter());

        // Every hit has to land, so clear the vanilla invulnerability frames between blows.
        target.invulnerableTime = 0;
        target.hurt(FloweryDamage.jaPummel(level, player), state.omega ? 4.0F : 3.0F);
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        level.sendParticles(ParticleTypes.SWEEP_ATTACK,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                4, 0.4, 0.4, 0.4, 0.0);

        if (state.pummelHits >= PUMMEL_HITS) {
            level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                    24, 0.7, 0.7, 0.7, 0.1);
            finishPummel(state, level);
        }
    }

    /** Ends a Ja-Pummel, letting the mob move again and remembering it for the next one. */
    private static void finishPummel(FloweryPlayerState state, ServerLevel level) {
        if (state.pummelTarget != null && level.getEntity(state.pummelTarget) instanceof LivingEntity target) {
            target.setNoGravity(false);
        }
        state.lastTarget = state.pummelTarget;
        state.pummelTicks = 0;
        state.pummelTarget = null;
        // The drop back down after a combo must not be what hurts.
        state.graceTicks = GRACE_TICKS;
    }

    private static LivingEntity findTarget(ServerPlayer player, FloweryPlayerState state) {
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getLookAngle().scale(PUMMEL_REACH));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, reach,
                player.getBoundingBox().inflate(PUMMEL_REACH),
                entity -> entity instanceof LivingEntity && entity != player && entity.isAlive() && !(entity instanceof Player),
                PUMMEL_REACH * PUMMEL_REACH);
        if (hit != null && hit.getEntity() instanceof LivingEntity looked) {
            return looked;
        }

        // Nothing in the crosshair: go back to whatever this player was last pummelling.
        if (state.lastTarget != null
                && player.serverLevel().getEntity(state.lastTarget) instanceof LivingEntity remembered
                && remembered.isAlive() && !(remembered instanceof Player)
                && remembered.distanceTo(player) <= PUMMEL_REACH) {
            return remembered;
        }
        return null;
    }

    /* ------------------------------------------------------------------ shared */

    /** The effects this player is running, as the client draws them. */
    public static int flagsOf(FloweryPlayerState state) {
        int flags = 0;
        if (state.omega) {
            flags |= PlayerFlagsPayload.OMEGA;
        }
        if (state.fastRun) {
            flags |= PlayerFlagsPayload.FAST_RUN;
        }
        if (state.jaronaDash > 0) {
            flags |= PlayerFlagsPayload.DASH;
        }
        return flags;
    }

    /** Tells the clients around the player when the effects they draw change. */
    public static void syncFlags(ServerPlayer player, FloweryPlayerState state) {
        int flags = flagsOf(state);
        if (flags != state.sentFlags) {
            state.sentFlags = flags;
            FloweryNetwork.sendFlags(player, flags);
        }
    }

    private static void applyDefense(ServerPlayer player, FloweryPlayerState state) {
        AttributeInstance armor = player.getAttribute(Attributes.ARMOR);
        if (armor == null) {
            return;
        }

        double amount = state.omega ? OMEGA_ARMOR : NORMAL_ARMOR;
        AttributeModifier existing = armor.getModifier(DEFENSE_ID);
        if (existing != null && existing.amount() == amount) {
            return;
        }
        if (existing != null) {
            armor.removeModifier(DEFENSE_ID);
        }
        armor.addTransientModifier(new AttributeModifier(DEFENSE_ID, amount, AttributeModifier.Operation.ADD_VALUE));
    }

    public static boolean isFlying(ServerPlayer player, FloweryPlayerState state) {
        return state.flying || player.getAbilities().flying;
    }
}
