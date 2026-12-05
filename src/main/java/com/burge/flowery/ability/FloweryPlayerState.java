package com.burge.flowery.ability;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything the mod remembers about one player's Flowery moves. */
public final class FloweryPlayerState {
    private static final Map<UUID, FloweryPlayerState> STATES = new HashMap<>();

    public static FloweryPlayerState get(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new FloweryPlayerState());
    }

    /** The state of a player the mod already knows about, without creating one. */
    public static FloweryPlayerState peek(ServerPlayer player) {
        return STATES.get(player.getUUID());
    }

    public static void remove(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    private FloweryPlayerState() {
    }

    /* ------------------------------------------------------------------ Jarona */

    /** Game time at which the Jarona cooldown ends. */
    public long jaronaReadyAt;
    /** Ticks left of the fifth of a second charge up. */
    public int jaronaCharge;
    /** Ticks left of the dash itself. */
    public int jaronaDash;
    /** A flying Jarona passes through mobs instead of bouncing off the first one. */
    public boolean jaronaThrough;
    public Vec3 jaronaDirection = Vec3.ZERO;
    /** Where the player was frozen when the charge up began. */
    public Vec3 jaronaAnchor;
    public final Set<UUID> jaronaHits = new HashSet<>();

    /** A Ja Kidding dash halts in front of a mob instead of striking it. */
    public boolean kidding;
    /** The mob a Ja Kidding dash is heading for, or null when there was nothing ahead. */
    public UUID kiddingTarget;

    /* --------------------------------------------------------- Mysterious Wind */

    public long windReadyAt;

    /* --------------------------------------------------------------- Prism Blow */

    public long prismReadyAt;

    /* ---------------------------------------------------------------- Fast Run */

    public boolean fastRun;
    /** Whether Fast Run still lays its sunflower plates behind and ahead of the player. */
    public boolean platforms = true;

    /* ------------------------------------------------------------------ Flying */

    public boolean flying;

    /* --------------------------------------------------------------- Ja-Pummel */

    public int pummelTicks;
    public int pummelHits;
    public int pummelDelay;
    public UUID pummelTarget;
    /** The last mob this player pummelled, so it can be picked up again after a knockback. */
    public UUID lastTarget;

    /* ---------------------------------------------------------- Omega Flowery */

    public boolean omega;
    public int omegaTicks;
    /** Ticks counted towards the next experience level Omega Flowery burns. */
    public int omegaLevelTicks;
    /** Ticks left of the power-up animation, and how long the whole animation is. */
    public int omegaSequence;
    public int omegaSequenceTotal;
    /** The line of the power-up the player is on. */
    public int omegaStep;

    /* ---------------------------------------------------------------- Voice */

    /** Talking blips still owed to the chat message this player just sent. */
    public int blips;
    /** Ticks left before the next blip, so a message ticks out one noise at a time. */
    public int blipCooldown;
    /** The normal blip played last, so the next one can avoid repeating it. */
    public int lastBlip = -1;
    /** Whether this player talks with the fast serious sound instead of the normal three. */
    public boolean seriousBlips;

    /* ---------------------------------------------------------------- Damage */

    /** Ticks of immunity left after a move, so the landing or a last swing cannot hurt. */
    public int graceTicks;

    /* ---------------------------------------------------------------- Clients */

    /** The effect flags last sent to the clients, so only changes travel over the network. */
    public int sentFlags;
}
