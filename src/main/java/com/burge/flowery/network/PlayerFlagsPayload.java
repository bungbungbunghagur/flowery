package com.burge.flowery.network;

import com.burge.flowery.FloweryMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Tells the clients around a player which Flowery effects they are running, so they can draw the
 * rainbow body, the afterimages and the Omega Flowery music.
 */
public record PlayerFlagsPayload(int entityId, int flags) implements CustomPacketPayload {
    public static final int OMEGA = 1;
    public static final int FAST_RUN = 2;
    public static final int DASH = 4;
    public static final int MOVING = OMEGA | FAST_RUN | DASH;

    public static final CustomPacketPayload.Type<PlayerFlagsPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "player_flags"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerFlagsPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, PlayerFlagsPayload::entityId,
                    ByteBufCodecs.VAR_INT, PlayerFlagsPayload::flags, PlayerFlagsPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
