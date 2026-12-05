package com.burge.flowery.voice;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.ability.FloweryAbilities;
import com.burge.flowery.ability.FloweryPlayerState;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Plays a Flowery voiceclip from the talking player whenever a chat message matches one, and
 * otherwise speaks the message out in talking blips.
 */
@EventBusSubscriber(modid = FloweryMod.MODID)
public final class VoiceclipHandler {
    private VoiceclipHandler() {
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String message = event.getMessage().getString();

        String key = ClipMatcher.resolve(message);
        if (key != null) {
            // The line is being said properly, so the talking blips stay quiet for it.
            VoicePlayer.play(player, key);
            return;
        }

        Voiceblips.speak(FloweryPlayerState.get(player), message);
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VoicePlayer.play(player, "goodbye");
            FloweryAbilities.reset(player);
        }
    }
}
