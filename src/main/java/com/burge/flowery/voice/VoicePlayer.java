package com.burge.flowery.voice;

import com.burge.flowery.registry.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Plays Flowery's voiceclips bound to the player, so a clip keeps following whoever is talking. */
public final class VoicePlayer {
    private VoicePlayer() {
    }

    public static void play(ServerPlayer player, String key) {
        SoundEvent sound = ModSounds.get(key);
        if (sound != null) {
            play(player, sound, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    public static void play(ServerPlayer player, SoundEvent sound, SoundSource source, float volume, float pitch) {
        player.serverLevel().playSound(null, player, sound, source, volume, pitch);
    }
}
