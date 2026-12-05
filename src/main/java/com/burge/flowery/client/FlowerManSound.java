package com.burge.flowery.client;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * The Flower Man song. It loops for as long as Omega Flowery runs, and fades itself out a little
 * every tick once Omega Flowery is over.
 */
public final class FlowerManSound extends AbstractSoundInstance implements TickableSoundInstance {
    private static final float FADE_STEP = 0.02F;

    private boolean fading;
    private boolean stopped;
    private float fade = 1.0F;
    private float musicVolume = 1.0F;

    public FlowerManSound(SoundEvent event) {
        super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.relative = true;
        this.looping = true;
        this.volume = 1.0F;
    }

    public void fadeOut() {
        this.fading = true;
    }

    /** Volume from the Music & Sounds slider. */
    public void setMusicVolume(float volume) {
        this.musicVolume = Math.max(0.0F, Math.min(1.0F, volume));
        this.volume = this.fade * this.musicVolume;
    }

    @Override
    public boolean isLooping() {
        return true;
    }

    @Override
    public boolean isStopped() {
        return this.stopped;
    }

    /** Stops the song once the fade has reached nothing. */
    public void stop() {
        this.stopped = true;
    }

    @Override
    public void tick() {
        if (!this.fading) {
            return;
        }
        this.fade -= FADE_STEP;
        if (this.fade <= 0.0F) {
            this.fade = 0.0F;
            this.volume = 0.0F;
            stop();
            return;
        }
        this.volume = this.fade * this.musicVolume;
    }
}
