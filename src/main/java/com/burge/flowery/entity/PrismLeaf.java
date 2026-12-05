package com.burge.flowery.entity;

import com.burge.flowery.ability.FloweryDamage;
import com.burge.flowery.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * One leaf of a Prism Blow. The leaves go straight through whatever they touch instead of stopping,
 * so one volley can carve through a whole line of mobs, and each one is gone once it has flown ten
 * blocks from where it was thrown.
 */
public class PrismLeaf extends ThrowableItemProjectile {
    /** How far a leaf flies before it vanishes, in any direction. */
    private static final double MAX_DISTANCE = 10.0;
    /** Four hearts. */
    private static final float DAMAGE = 8.0F;

    /** Everything this leaf has already cut, so passing through a mob only hits it once. */
    private final Set<UUID> struck = new HashSet<>();
    private Vec3 origin;

    public PrismLeaf(EntityType<? extends PrismLeaf> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public PrismLeaf(Level level, LivingEntity shooter) {
        super(ModEntities.PRISM_LEAF.get(), shooter, level);
        setNoGravity(true);
    }

    /** Cherry grove leaves, thrown like a blade. */
    @Override
    protected Item getDefaultItem() {
        return Items.CHERRY_LEAVES;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || isRemoved()) {
            return;
        }

        if (origin == null) {
            origin = position();
        }
        if (origin.distanceTo(position()) >= MAX_DISTANCE) {
            discard();
            return;
        }

        if (tickCount % 2 == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.CHERRY_LEAVES,
                    getX(), getY(), getZ(), 1, 0.05, 0.05, 0.05, 0.01);
        }
    }

    /** Piercing: an entity never stops a leaf, and only a wall takes it out of the air. */
    @Override
    protected void onHit(HitResult result) {
        if (result instanceof EntityHitResult entityHit) {
            onHitEntity(entityHit);
        } else if (result.getType() == HitResult.Type.BLOCK) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity entity = result.getEntity();
        if (level().isClientSide || !(entity instanceof LivingEntity target) || entity instanceof Player) {
            return;
        }
        if (!struck.add(entity.getUUID()) || !(getOwner() instanceof Player owner)) {
            return;
        }

        ServerLevel level = (ServerLevel) level();
        // Every leaf has to land, even on a mob that was just hit by the leaf before it.
        target.invulnerableTime = 0;
        target.hurt(FloweryDamage.prismBlow(level, owner), DAMAGE);

        Vec3 push = getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize().scale(0.35);
        target.push(push.x, 0.15, push.z);
        target.hurtMarked = true;

        level.sendParticles(ParticleTypes.CRIT,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                8, 0.3, 0.3, 0.3, 0.2);
    }
}
