package com.burge.flowery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Flowery's own menu: the Flower Man volume, the voiceclip toggle and the skin Omega Flowery wears,
 * picked from a file on the player's computer. The talking sound is switched with its key in game.
 */
public final class FloweryConfigScreen extends Screen {
    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int GAP = 26;
    private static final int RESET_WIDTH = 58;

    private final Screen parent;
    private Button skinButton;

    public FloweryConfigScreen(Screen parent) {
        super(Component.literal("Flowery"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = this.width / 2 - WIDTH / 2;
        int y = this.height / 2 - 78;

        addRenderableWidget(new VolumeSlider(x, y, WIDTH, HEIGHT, FloweryConfig.MUSIC_VOLUME.get()));
        y += GAP;

        addRenderableWidget(Button.builder(voiceclipLabel(), button -> {
            FloweryConfig.VOICECLIPS.set(!FloweryConfig.VOICECLIPS.get());
            saveChanged();
            button.setMessage(voiceclipLabel());
        }).bounds(x, y, WIDTH, HEIGHT).build());
        y += GAP;

        skinButton = addRenderableWidget(Button.builder(skinLabel(), button -> chooseSkin())
                .bounds(x, y, WIDTH - RESET_WIDTH - 4, HEIGHT).build());
        addRenderableWidget(Button.builder(Component.literal("Default"), button -> resetSkin())
                .bounds(x + WIDTH - RESET_WIDTH, y, RESET_WIDTH, HEIGHT).build());
        y += GAP + 14;

        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(x, y, WIDTH, HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 104, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        FloweryConfigSaver.markDirty();
        FloweryConfigSaver.saveNow();
        Minecraft.getInstance().setScreen(this.parent);
    }

    /** Opens the file dialog and wears whatever PNG the player picks. */
    private void chooseSkin() {
        String chosen = SkinFilePicker.pickPng(FloweryConfig.OMEGA_SKIN_FILE.get());
        if (chosen == null || chosen.isBlank()) {
            return;
        }
        FloweryConfig.OMEGA_SKIN_FILE.set(chosen);
        OmegaSkins.reload();
        saveChanged();
        this.skinButton.setMessage(skinLabel());
    }

    private void resetSkin() {
        FloweryConfig.OMEGA_SKIN_FILE.set("");
        OmegaSkins.reload();
        saveChanged();
        this.skinButton.setMessage(skinLabel());
    }

    private static void saveChanged() {
        FloweryConfigSaver.markDirty();
        FloweryConfigSaver.saveNow();
    }

    private static Component voiceclipLabel() {
        return Component.literal("Voiceclips: " + (FloweryConfig.VOICECLIPS.get() ? "ON" : "OFF"));
    }

    private static Component skinLabel() {
        String file = OmegaSkins.fileName();
        return Component.literal("Omega skin: " + (file == null ? "Flowery" : file));
    }

    private static final class VolumeSlider extends AbstractSliderButton {
        private VolumeSlider(int x, int y, int width, int height, double value) {
            super(x, y, width, height, Component.empty(), value);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Flower Man volume: " + Math.round(this.value * 100.0) + "%"));
        }

        @Override
        protected void applyValue() {
            FloweryConfig.MUSIC_VOLUME.set(this.value);
            OmegaMusic.setVolume((float) this.value);
            FloweryConfigSaver.markDirty();
        }
    }
}
