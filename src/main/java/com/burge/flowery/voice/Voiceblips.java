package com.burge.flowery.voice;

import com.burge.flowery.ability.FloweryPlayerState;
import net.minecraft.server.level.ServerPlayer;

import java.util.concurrent.ThreadLocalRandom;

/**
 * The talking sounds a chat message is spoken with. One blip is owed for every character of the
 * message, and the queue plays them one after another, so a message ticks out over its length
 * instead of arriving as a single noise.
 */
public final class Voiceblips {
    /** Ticks between two normal blips. */
    private static final int GAP = 2;
    /** The serious sound runs faster, the way the talking sound does in Deltarune. */
    private static final int SERIOUS_GAP = 1;
    /** Never queue more than this from one message, however long it is. */
    private static final int MAX_BLIPS = 160;

    /** The three normal blips, picked at random and never the same one twice in a row. */
    private static final String[] NORMAL = {"voicenoise_1", "voicenoise_2", "voicenoise_3"};
    /** The one serious blip, used in place of all three when serious talking is on. */
    private static final String SERIOUS = "voicenoise_loop";

    private Voiceblips() {
    }

    /** Queues one blip for every character of a message that has no voiceline of its own. */
    public static void speak(FloweryPlayerState state, String message) {
        int characters = 0;
        for (int i = 0; i < message.length(); i++) {
            if (!Character.isWhitespace(message.charAt(i))) {
                characters++;
            }
        }
        if (characters <= 0) {
            return;
        }
        state.blips = Math.min(MAX_BLIPS, state.blips + characters);
    }

    /** Plays the next blip once the gap has passed, until the message has been spoken out. */
    public static void tick(ServerPlayer player, FloweryPlayerState state) {
        if (state.blips <= 0) {
            return;
        }
        if (state.blipCooldown > 0) {
            state.blipCooldown--;
            return;
        }

        state.blips--;

        if (state.seriousBlips) {
            state.blipCooldown = SERIOUS_GAP;
            VoicePlayer.play(player, SERIOUS);
            return;
        }

        state.blipCooldown = GAP;
        state.lastBlip = nextNormal(state.lastBlip);
        VoicePlayer.play(player, NORMAL[state.lastBlip]);
    }

    /** One of the three normal blips at random, never the same one that just played. */
    private static int nextNormal(int last) {
        int next = ThreadLocalRandom.current().nextInt(NORMAL.length);
        if (next == last) {
            // Step on from the repeat by a random amount, which lands on either of the other two.
            next = (next + 1 + ThreadLocalRandom.current().nextInt(NORMAL.length - 1)) % NORMAL.length;
        }
        return next;
    }
}
