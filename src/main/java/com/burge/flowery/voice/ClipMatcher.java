package com.burge.flowery.voice;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Turns a chat message into a voiceclip key.
 *
 * <p>Every clip is triggered by its own phrase: the file name after {@code voiceclip_}, with
 * underscores read as spaces. Some of the exported names have no underscores between the words
 * (for example {@code heyguys} or {@code itsmeflowery}); those still fire when the phrase is typed
 * with spaces, because matching ignores spacing between the letters of a phrase.</p>
 *
 * <p>Clips ending in {@code _weak} only fire when the whole message is lowercase and clips ending
 * in {@code _strong} only when it is uppercase. Clips that share a base name are variants and one
 * is picked at random.</p>
 */
public final class ClipMatcher {
    private record Entry(GeneratedClips.Group group, String phrase, String tight, Pattern pattern) {
    }

    /** Phrases shorter than this only match when the message is exactly that phrase. */
    private static final int MIN_CONTAINED_LENGTH = 3;

    /**
     * Clips that now belong to a move rather than to chat. "Ja kidding" and "Prism Blow" are said by
     * the moves themselves, so typing them no longer plays anything.
     */
    private static final Set<String> MOVE_ONLY = Set.of("ja_kidding", "prism_blow");

    private static final List<Entry> ENTRIES = build();

    private ClipMatcher() {
    }

    private static List<Entry> build() {
        List<Entry> entries = new ArrayList<>();
        for (GeneratedClips.Group group : GeneratedClips.GROUPS) {
            if (isMoveOnly(group)) {
                continue;
            }
            String phrase = group.phrase().trim();
            if (phrase.isEmpty()) {
                continue;
            }
            entries.add(new Entry(group, phrase, phrase.replace(" ", ""), buildPattern(phrase)));
        }
        // Longest phrase first, so "hey guys" wins over "hey".
        entries.sort(Comparator.comparingInt((Entry entry) -> entry.tight().length()).reversed());
        return List.copyOf(entries);
    }

    /** Whether every clip behind this phrase is played by a move now. */
    private static boolean isMoveOnly(GeneratedClips.Group group) {
        List<String> keys = new ArrayList<>(List.of(group.normal()));
        if (group.weak() != null) {
            keys.add(group.weak());
        }
        if (group.strong() != null) {
            keys.add(group.strong());
        }
        return !keys.isEmpty() && MOVE_ONLY.containsAll(keys);
    }

    /**
     * Builds a pattern that matches the phrase anywhere in a message, with any amount of spacing
     * between its letters. That makes "hey guys", "heyguys" and "HEY, GUYS!" all hit the same clip,
     * and lets apostrophes work naturally ("heh it's my jarona" for {@code heh_it_s_my_jarona}).
     */
    private static Pattern buildPattern(String phrase) {
        StringBuilder pattern = new StringBuilder("(?<!\\w)");
        boolean first = true;
        for (char c : phrase.toCharArray()) {
            if (Character.isLetterOrDigit(c)) {
                if (!first) {
                    pattern.append("\\s*");
                }
                pattern.append(c);
                first = false;
            }
        }
        pattern.append("(?!\\w)");
        return Pattern.compile(pattern.toString());
    }

    /** @return the clip key to play, or {@code null} when nothing matched. */
    public static String resolve(String message) {
        String spaced = normalizeSpaced(message);
        if (spaced.isEmpty()) {
            return null;
        }

        boolean hasLetters = message.chars().anyMatch(Character::isLetter);
        boolean allLower = hasLetters && message.equals(message.toLowerCase(Locale.ROOT));
        boolean allUpper = hasLetters && !allLower && message.equals(message.toUpperCase(Locale.ROOT));

        for (Entry entry : ENTRIES) {
            if (entry.tight().length() < MIN_CONTAINED_LENGTH) {
                if (!spaced.equals(entry.phrase())) {
                    continue;
                }
            } else if (!entry.pattern().matcher(spaced).find()) {
                continue;
            }
            return choose(entry.group(), allLower, allUpper);
        }

        return null;
    }

    private static String choose(GeneratedClips.Group group, boolean allLower, boolean allUpper) {
        String[] candidates = group.candidates(allLower, allUpper);
        return candidates[ThreadLocalRandom.current().nextInt(candidates.length)];
    }

    private static String normalizeSpaced(String message) {
        StringBuilder builder = new StringBuilder(message.length());
        boolean pendingSpace = false;
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                if (pendingSpace && builder.length() > 0) {
                    builder.append(' ');
                }
                pendingSpace = false;
                builder.append(Character.toLowerCase(c));
            } else {
                pendingSpace = true;
            }
        }
        return builder.toString();
    }
}
