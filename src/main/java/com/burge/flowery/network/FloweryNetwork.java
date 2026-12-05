package com.burge.flowery.network;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.ability.FloweryAbilities;
import com.burge.flowery.ability.FloweryPlayerState;
import com.burge.flowery.ability.OmegaFlowery;
import com.burge.flowery.client.FloweryEffects;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = FloweryMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class FloweryNetwork {
    private FloweryNetwork() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(AbilityPayload.TYPE, AbilityPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        switch (payload.action()) {
                            case AbilityPayload.JARONA -> FloweryAbilities.jarona(player);
                            case AbilityPayload.MYSTERIOUS_WIND -> FloweryAbilities.mysteriousWind(player);
                            case AbilityPayload.FAST_RUN -> FloweryAbilities.toggleFastRun(player);
                            case AbilityPayload.FLY -> FloweryAbilities.toggleFly(player);
                            case AbilityPayload.JA_PUMMEL -> FloweryAbilities.jaPummel(player);
                            case AbilityPayload.JA_KIDDING -> FloweryAbilities.jaKidding(player);
                            case AbilityPayload.OMEGA -> OmegaFlowery.toggle(player);
                            case AbilityPayload.PRISM_BLOW -> FloweryAbilities.prismBlow(player);
                            case AbilityPayload.PLATFORMS -> FloweryAbilities.togglePlatforms(player);
                            default -> {
                            }
                        }
                    }
                }));

        // The talking sounds are played from the server, so the client tells it which kind to use.
        registrar.playToServer(VoiceModePayload.TYPE, VoiceModePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        FloweryPlayerState.get(player).seriousBlips = payload.serious();
                    }
                }));

        registrar.playToClient(PlayerFlagsPayload.TYPE, PlayerFlagsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(
                        () -> FloweryEffects.handle(payload.entityId(), payload.flags())));
    }

    /** Tells the player and everyone who can see them which effects are running. */
    public static void sendFlags(ServerPlayer player, int flags) {
        if (player.hasDisconnected()) {
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PlayerFlagsPayload(player.getId(), flags));
    }
}
