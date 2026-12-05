package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Turns the skin file picked in the menu into the texture Omega Flowery is drawn with. */
public final class OmegaSkins {
    private static final ResourceLocation FALLBACK =
            ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "textures/entity/omega_flowery.png");

    /** The path last read from the config, so the file is only read again when it changes. */
    private static String loadedPath = "";
    private static ResourceLocation loadedTexture = FALLBACK;
    private static int counter;

    private OmegaSkins() {
    }

    public static ResourceLocation texture() {
        String path;
        try {
            path = FloweryConfig.OMEGA_SKIN_FILE.get();
        } catch (IllegalStateException notLoadedYet) {
            // Rendering can be asked for before the config is read; the mod's own skin is a safe answer.
            return FALLBACK;
        }

        if (path == null || path.isBlank()) {
            if (!loadedPath.isEmpty()) {
                release();
                loadedPath = "";
            }
            return FALLBACK;
        }
        if (path.equals(loadedPath)) {
            return loadedTexture;
        }

        loadedPath = path;
        loadedTexture = load(path);
        return loadedTexture;
    }

    /** Forgets the loaded file so the picked one is read again, used when the menu changes it. */
    public static void reload() {
        release();
        loadedPath = "";
    }

    /** The file name to show in the menu, or null while the built-in skin is in use. */
    public static String fileName() {
        try {
            String path = FloweryConfig.OMEGA_SKIN_FILE.get();
            if (path == null || path.isBlank()) {
                return null;
            }
            Path file = Path.of(path).getFileName();
            return file == null ? path : file.toString();
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    private static ResourceLocation load(String path) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return FALLBACK;
        }

        NativeImage image = null;
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            image = NativeImage.read(in);
            int width = image.getWidth();
            int height = image.getHeight();
            if (width < 64 || height < 32 || (height != width && height * 2 != width)) {
                // Not a player skin; keep the one that comes with the mod rather than a garbled body.
                image.close();
                return FALLBACK;
            }

            DynamicTexture texture = new DynamicTexture(image);
            image = null; // the texture owns the image now, and closes it with itself

            counter++;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "omega_skin_" + counter);
            release();
            minecraft.getTextureManager().register(id, texture);
            return id;
        } catch (IOException | RuntimeException brokenFile) {
            if (image != null) {
                image.close();
            }
            return FALLBACK;
        }
    }

    /** Drops the texture read from a file, so picking a new one does not pile them up. */
    private static void release() {
        if (loadedTexture == FALLBACK || loadedTexture == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.getTextureManager().release(loadedTexture);
        }
        loadedTexture = FALLBACK;
    }
}
