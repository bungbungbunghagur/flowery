package com.burge.flowery.network;

import com.burge.flowery.FloweryMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Tells the server which talking sound this player wants, because the blips are played from the
 * server and a dedicated server cannot read the client's settings.
 */
public record VoiceModePayload(boolean serious) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<VoiceModePayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "voice_mode"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VoiceModePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, VoiceModePayload::serious, VoiceModePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
