package com.burge.flowery.network;

import com.burge.flowery.FloweryMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sent by the client when one of the Flowery keys is pressed; the server validates and runs it. */
public record AbilityPayload(int action) implements CustomPacketPayload {
    public static final int JARONA = 0;
    public static final int MYSTERIOUS_WIND = 1;
    public static final int FAST_RUN = 2;
    public static final int FLY = 3;
    public static final int JA_PUMMEL = 4;
    public static final int JA_KIDDING = 5;
    public static final int OMEGA = 6;
    public static final int PRISM_BLOW = 7;
    public static final int PLATFORMS = 8;

    public static final CustomPacketPayload.Type<AbilityPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "ability"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, AbilityPayload::action, AbilityPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
