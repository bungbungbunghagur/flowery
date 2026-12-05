package com.burge.flowery.ability;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** The sunflower platforms Fast Run leaves behind, and the timer that takes them away again. */
@EventBusSubscriber(modid = FloweryMod.MODID)
public final class FlowerPlatforms {
    /** Ticks a platform stays in the world before it withers. */
    private static final int LIFETIME = 60;
    /** How far in front of the player the next plate of the path is laid. */
    private static final double AHEAD = 2.0;
    private static final Map<ResourceKey<Level>, Map<BlockPos, Long>> PLACED = new HashMap<>();

    private FlowerPlatforms() {
    }

    /** Lays sunflower plates under the running player and out in front for them to run onto. */
    public static void place(ServerPlayer player) {
        ServerLevel level = player.serverLevel();

        // The plate fills the top half of its cell and overhangs half a block to every side, so its
        // surface has to sit exactly on a block boundary at or under the player's feet. Putting it
        // in the cell below the feet lands that surface on floor(feetY), which can never swallow the
        // player's legs: a platform that did is what used to stop them dead mid-run.
        int surface = (int) Math.floor(player.getBoundingBox().minY + 1.0E-5);
        Vec3 heading = heading(player);

        put(level, player.getX(), surface, player.getZ());
        // The path runs ahead of the player, so the floor is there before they step onto it.
        put(level, player.getX() + heading.x * AHEAD, surface, player.getZ() + heading.z * AHEAD);
    }

    /**
     * Carries a Fast Run over water: the plates are laid on the top of the water and the player is
     * lifted onto them, so the surface becomes something to run along instead of swim through.
     */
    public static void runOnWater(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 heading = heading(player);
        int feet = (int) Math.floor(player.getBoundingBox().minY + 1.0E-5);

        BlockPos surface = waterSurface(level, player.getX(), player.getZ(), feet);
        if (surface == null) {
            return;
        }

        // Stand on the water before the plate goes in, so it never ends up inside the player.
        double top = surface.getY() + 1.0;
        if (player.getBoundingBox().minY < top - 0.02) {
            player.teleportTo(player.getX(), top, player.getZ());
            player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            player.hurtMarked = true;
            player.resetFallDistance();
        }

        put(level, surface);
        BlockPos ahead = waterSurface(level, player.getX() + heading.x * AHEAD,
                player.getZ() + heading.z * AHEAD, feet);
        if (ahead != null) {
            put(level, ahead);
        }
    }

    /** The highest water block near the player's feet, or null when they are not near the surface. */
    private static BlockPos waterSurface(Level level, double x, double z, int feet) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = feet + 3; y >= feet - 6; y--) {
            pos.set(Mth.floor(x), y, Mth.floor(z));
            if (level.getBlockState(pos).is(Blocks.WATER)) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** The way the player is running, or the way they are facing when they are not moving. */
    private static Vec3 heading(ServerPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        Vec3 heading = new Vec3(motion.x, 0.0, motion.z);
        if (heading.lengthSqr() < 1.0E-4) {
            Vec3 look = player.getLookAngle();
            heading = new Vec3(look.x, 0.0, look.z);
        }
        if (heading.lengthSqr() < 1.0E-4) {
            return new Vec3(0.0, 0.0, -1.0);
        }
        return heading.normalize();
    }

    private static void put(ServerLevel level, double x, int surface, double z) {
        put(level, BlockPos.containing(x, surface, z).below());
    }

    private static void put(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos)) {
            return;
        }

        Map<BlockPos, Long> placed = PLACED.computeIfAbsent(level.dimension(), key -> new HashMap<>());

        BlockState existing = level.getBlockState(pos);
        if (existing.is(ModBlocks.FLOWER_PLATFORM.get())) {
            // Keep the platform the player is running on alive while they are still crossing it.
            placed.put(pos, level.getGameTime() + LIFETIME);
            return;
        }
        // Water is fair game, so the surface of a lake or ocean can be run across.
        if (!existing.isAir() && !existing.is(Blocks.WATER)) {
            return;
        }

        level.setBlock(pos, ModBlocks.FLOWER_PLATFORM.get().defaultBlockState(), Block.UPDATE_ALL);
        placed.put(pos, level.getGameTime() + LIFETIME);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (PLACED.isEmpty()) {
            return;
        }

        MinecraftServer server = event.getServer();
        Iterator<Map.Entry<ResourceKey<Level>, Map<BlockPos, Long>>> levels = PLACED.entrySet().iterator();
        while (levels.hasNext()) {
            Map.Entry<ResourceKey<Level>, Map<BlockPos, Long>> entry = levels.next();
            ServerLevel level = server.getLevel(entry.getKey());
            if (level == null) {
                levels.remove();
                continue;
            }

            long now = level.getGameTime();
            Map<BlockPos, Long> placed = entry.getValue();
            placed.entrySet().removeIf(platform -> remove(level, platform.getKey(), platform.getValue(), now));
            if (placed.isEmpty()) {
                levels.remove();
            }
        }
    }

    private static boolean remove(ServerLevel level, BlockPos pos, long expiresAt, long now) {
        if (now < expiresAt) {
            return false;
        }
        if (level.getBlockState(pos).is(ModBlocks.FLOWER_PLATFORM.get())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        return true;
    }
}
