package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.network.PlayerFlagsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The client's copy of which Flowery effects every player is running, plus the trail of
 * afterimages those players leave behind.
 */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class FloweryEffects {
    /** How long an afterimage stays on screen. */
    private static final int GHOST_LIFE = 12;
    /** How often a new afterimage is dropped. */
    private static final int GHOST_INTERVAL = 2;
    private static final int MAX_GHOSTS = 256;
    /** Below this squared speed the player is standing still and leaves no afterimages. */
    private static final double MOVING_SPEED = 0.0015;

    private static final Map<Integer, Integer> FLAGS = new HashMap<>();
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static int ticks;

    private FloweryEffects() {
    }

    /** One frozen copy of a player, exactly the pose and place they were in when it was dropped. */
    public static final class Ghost {
        public final int entityId;
        public final double x;
        public final double y;
        public final double z;
        public final float bodyRot;
        public final boolean blue;
        public final float hue;
        public int life = GHOST_LIFE;

        private Ghost(int entityId, double x, double y, double z, float bodyRot, boolean blue, float hue) {
            this.entityId = entityId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.bodyRot = bodyRot;
            this.blue = blue;
            this.hue = hue;
        }
    }

    public static int flags(int entityId) {
        Integer flags = FLAGS.get(entityId);
        return flags == null ? 0 : flags;
    }

    /** Whether this player is running Omega Flowery, as far as this client knows. */
    public static boolean isOmega(int entityId) {
        return (flags(entityId) & PlayerFlagsPayload.OMEGA) != 0;
    }

    public static List<Ghost> ghosts() {
        return GHOSTS;
    }

    public static void handle(int entityId, int flags) {
        if (flags == 0) {
            FLAGS.remove(entityId);
        } else {
            FLAGS.put(entityId, flags);
        }

    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            clear();
            return;
        }
        ticks++;

        for (Ghost ghost : GHOSTS) {
            ghost.life--;
        }
        GHOSTS.removeIf(ghost -> ghost.life <= 0);

        if (ticks % GHOST_INTERVAL != 0) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            // Reading the state every tick means the song can never be left behind by a lost packet.
            OmegaMusic.handle((flags(minecraft.player.getId()) & PlayerFlagsPayload.OMEGA) != 0);
        }
        boolean firstPerson = minecraft.options.getCameraType().isFirstPerson();
        for (AbstractClientPlayer player : level.players()) {
            if (GHOSTS.size() >= MAX_GHOSTS) {
                break;
            }
            int flags = flags(player.getId());
            if ((flags & PlayerFlagsPayload.MOVING) == 0) {
                continue;
            }
            if (player.isInvisible()) {
                continue;
            }
            if (firstPerson && player == minecraft.player) {
                continue;
            }
            if (player.getDeltaMovement().horizontalDistanceSqr() < MOVING_SPEED) {
                continue;
            }

            boolean blue = (flags & PlayerFlagsPayload.DASH) != 0 && (flags & PlayerFlagsPayload.OMEGA) == 0;
            float bodyRot = Mth.rotLerp(1.0F, player.yBodyRotO, player.yBodyRot);
            GHOSTS.add(new Ghost(player.getId(), player.getX(), player.getY(), player.getZ(),
                    bodyRot, blue, (ticks * 0.07F) % 1.0F));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        OmegaMusic.stop();
    }

    private static void clear() {
        FLAGS.clear();
        GHOSTS.clear();
    }
}
