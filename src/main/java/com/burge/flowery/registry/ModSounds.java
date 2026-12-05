package com.burge.flowery.registry;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.voice.GeneratedClips;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ModSounds {
    private ModSounds() {
    }

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, FloweryMod.MODID);

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> BY_KEY = new LinkedHashMap<>();

    /** The Flower Man song, played as music while Omega Flowery is active. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLOWER_MAN =
            SOUNDS.register("flower_man", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, "flower_man")));

    /**
     * The talking sounds: three normal blips played in order and one serious loop, none of which
     * come from the voiceclip export.
     */
    private static final String[] TALKING_KEYS = {
            "voicenoise_1", "voicenoise_2", "voicenoise_3", "voicenoise_loop"
    };

    static {
        for (String key : TALKING_KEYS) {
            BY_KEY.put(key, SOUNDS.register(key,
                    () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, key))));
        }
        for (String key : GeneratedClips.ALL_KEYS) {
            BY_KEY.put(key, SOUNDS.register(key,
                    () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(FloweryMod.MODID, key))));
        }
    }

    public static SoundEvent get(String key) {
        DeferredHolder<SoundEvent, SoundEvent> holder = BY_KEY.get(key);
        return holder == null ? null : holder.get();
    }
}
