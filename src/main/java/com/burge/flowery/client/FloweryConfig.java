package com.burge.flowery.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Flowery's own settings: the sound options and the skin Omega Flowery wears. */
public final class FloweryConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue MUSIC_VOLUME;
    public static final ModConfigSpec.BooleanValue VOICECLIPS;
    public static final ModConfigSpec.BooleanValue VOICEBLIPS_SERIOUS;
    public static final ModConfigSpec.ConfigValue<String> OMEGA_SKIN_FILE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Flowery's sound settings.").push("sounds");
        MUSIC_VOLUME = builder.comment("Volume of the Flower Man song that plays during Omega Flowery.")
                .defineInRange("flowerManVolume", 1.0, 0.0, 1.0);
        VOICECLIPS = builder.comment("Play Flowery's voiceclips.")
                .define("voiceclips", true);
        VOICEBLIPS_SERIOUS = builder.comment(
                        "Talk with the fast serious sound instead of the normal three.",
                        "The normal blips are picked at random, never the same one twice in a row.",
                        "Switched in game with the Serious Talking key, not from the menu.")
                .define("seriousVoiceblips", false);
        builder.pop();

        builder.comment("Omega Flowery's look.").push("omega");
        OMEGA_SKIN_FILE = builder.comment(
                        "Path of the skin image Omega Flowery wears, picked with the Omega skin button.",
                        "Leave it empty to wear the skin that comes with the mod.")
                .define("omegaSkinFile", "");
        builder.pop();
        SPEC = builder.build();
    }

    private FloweryConfig() {
    }
}
