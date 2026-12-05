package com.burge.flowery.client;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.nio.file.Files;
import java.nio.file.Path;

/** The operating system's "pick a file" dialog, narrowed down to PNG images. */
public final class SkinFilePicker {
    private SkinFilePicker() {
    }

    /**
     * Asks the player for a PNG, starting in the folder of the skin they have now.
     *
     * @return the chosen path, or null when the dialog was cancelled or could not be opened.
     */
    public static String pickPng(String current) {
        String start = folderOf(current);

        MemoryStack stack = MemoryStack.stackPush();
        try {
            PointerBuffer filters = stack.mallocPointer(1);
            filters.put(stack.UTF8("*.png"));
            filters.flip();
            return TinyFileDialogs.tinyfd_openFileDialog(
                    "Flowery - choose an Omega Flowery skin",
                    start == null ? "" : start,
                    filters,
                    "PNG image",
                    false);
        } catch (RuntimeException | LinkageError noDialog) {
            // No native dialog on this machine; the menu simply keeps the skin it had.
            return null;
        } finally {
            stack.close();
        }
    }

    private static String folderOf(String current) {
        try {
            if (current != null && !current.isBlank()) {
                Path parent = Path.of(current).toAbsolutePath().getParent();
                if (parent != null && Files.isDirectory(parent)) {
                    return parent.toString();
                }
            }
        } catch (RuntimeException ignored) {
            // Fall through to the dialog's own default folder.
        }
        return null;
    }
}
