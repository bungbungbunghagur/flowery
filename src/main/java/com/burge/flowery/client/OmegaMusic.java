package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Starts the Flower Man song when Omega Flowery begins and fades it out when it ends. */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class OmegaMusic {
    private static FlowerManSound song;

    private OmegaMusic() {
    }

    public static void handle(boolean active) {
        if (active) {
            if (song == null) {
                song = new FlowerManSound(ModSounds.FLOWER_MAN.get());
                song.setMusicVolume(FloweryConfig.MUSIC_VOLUME.get().floatValue());
                Minecraft.getInstance().getSoundManager().play(song);
            }
        } else if (song != null) {
            song.fadeOut();
        }
    }

    /** Applies the Music & Sounds slider to the song while it is playing. */
    public static void setVolume(float volume) {
        if (song != null) {
            song.setMusicVolume(volume);
        }
    }

    public static void stop() {
        if (song != null) {
            Minecraft.getInstance().getSoundManager().stop(song);
            song = null;
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (song != null && song.isStopped()) {
            song = null;
        }
    }
}
