package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Flowery's own music slider and voiceclip toggle, in Options > Music & Sounds. */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class FlowerySoundSettings {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 20;
    private static final String SONG = "flower_man";
    private static final String TALKING = "voicenoise_";

    private FlowerySoundSettings() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SoundOptionsScreen screen)) {
            return;
        }

        event.addListener(new MusicSlider(8, 8, WIDTH, HEIGHT, FloweryConfig.MUSIC_VOLUME.get()));
        event.addListener(Button.builder(voiceclipLabel(), button -> {
            boolean enabled = !FloweryConfig.VOICECLIPS.get();
            FloweryConfig.VOICECLIPS.set(enabled);
            FloweryConfigSaver.markDirty();
            FloweryConfigSaver.saveNow();
            button.setMessage(voiceclipLabel());
        }).bounds(screen.width - WIDTH - 8, 8, WIDTH, HEIGHT).build());
    }

    /**
     * Drops the voiceclips on their way to the sound engine when they are turned off. The talking
     * blips are not voiceclips, so they keep playing.
     */
    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        if (FloweryConfig.VOICECLIPS.get()) {
            return;
        }

        SoundInstance sound = event.getSound();
        if (sound == null) {
            return;
        }
        ResourceLocation location = sound.getLocation();
        if (!location.getNamespace().equals(FloweryMod.MODID)) {
            return;
        }
        if (location.getPath().equals(SONG) || location.getPath().startsWith(TALKING)) {
            return;
        }
        event.setSound(null);
    }

    private static Component voiceclipLabel() {
        return Component.literal("Voiceclips: " + (FloweryConfig.VOICECLIPS.get() ? "ON" : "OFF"));
    }

    private static final class MusicSlider extends AbstractSliderButton {
        private MusicSlider(int x, int y, int width, int height, double value) {
            super(x, y, width, height, Component.empty(), value);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Flower Man: " + Math.round(this.value * 100.0) + "%"));
        }

        @Override
        protected void applyValue() {
            FloweryConfig.MUSIC_VOLUME.set(this.value);
            OmegaMusic.setVolume((float) this.value);
            FloweryConfigSaver.markDirty();
        }
    }
}
