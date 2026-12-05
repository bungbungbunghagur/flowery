package com.burge.flowery.ability;

import com.burge.flowery.FloweryMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** How Flowery takes hits and how hard he hits, both changed while a move is running or he is Omega. */
@EventBusSubscriber(modid = FloweryMod.MODID)
public final class FloweryCombat {
    /** Omega Flowery hits this much harder with plain vanilla attacks. */
    private static final float OMEGA_VANILLA_DAMAGE = 1.5F;

    private FloweryCombat() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isUntouchable(player)) {
            event.setCanceled(true);
            return;
        }

        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker) || attacker == event.getEntity()) {
            return;
        }
        FloweryPlayerState state = FloweryPlayerState.peek(attacker);
        // The mod's own moves already scale their damage, so only vanilla hits are boosted here.
        if (state != null && state.omega && !isFloweryDamage(event.getSource())) {
            event.setAmount(event.getAmount() * OMEGA_VANILLA_DAMAGE);
        }
    }

    /**
     * A Jarona charge or dash swats projectiles aside, in either form. An arrow or a thrown item is
     * turned around and sent back the way it came, now owned by the player who parried it, so it can
     * hit whoever fired it; a fireball cannot be steered and is simply snuffed out.
     */
    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (projectile.level().isClientSide) {
            return;
        }
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        FloweryPlayerState state = FloweryPlayerState.peek(player);
        if (state == null || (state.jaronaCharge <= 0 && state.jaronaDash <= 0)) {
            return;
        }

        event.setCanceled(true);
        ServerLevel level = player.serverLevel();
        Vec3 motion = projectile.getDeltaMovement();
        Vec3 back = motion.lengthSqr() < 1.0E-4 ? player.getLookAngle() : motion.normalize().scale(-1.0);

        level.sendParticles(ParticleTypes.CHERRY_LEAVES,
                player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, player, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.6F);

        if (projectile instanceof AbstractHurtingProjectile) {
            projectile.discard();
            return;
        }

        Vec3 away = player.getEyePosition().add(back.scale(0.7));
        projectile.setPos(away.x, away.y, away.z);
        projectile.setOwner(player);
        projectile.setDeltaMovement(back.scale(Math.max(motion.length(), 0.8)));
        projectile.hurtMarked = true;
    }

    /** The landing after a dash or a combo is part of the move, so it must not hurt either. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isUntouchable(player)) {
            event.setCanceled(true);
            player.resetFallDistance();
        }
    }

    /**
     * Nothing can land a hit while Jarona is charging or dashing, while Ja Kidding pulls up, while
     * the Omega power up holds the player in the air, or while Ja-Pummel has hold of a mob, and
     * nothing can land in the moment just after one of those moves either.
     */
    private static boolean isUntouchable(ServerPlayer player) {
        FloweryPlayerState state = FloweryPlayerState.peek(player);
        return state != null && (state.jaronaCharge > 0
                || state.jaronaDash > 0
                || state.pummelTicks > 0
                || state.omegaSequence > 0
                || state.graceTicks > 0);
    }

    private static boolean isFloweryDamage(DamageSource source) {
        return source.typeHolder().unwrapKey()
                .map(key -> key.location().getNamespace().equals(FloweryMod.MODID))
                .orElse(false);
    }
}
