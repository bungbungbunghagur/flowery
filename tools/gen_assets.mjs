#!/usr/bin/env node
/**
 * Generates the Flowery mod's assets from the exported Deltarune sound folder:
 *   - converts every .wav voiceclip to .ogg under assets/flowery/sounds/
 *   - writes assets/flowery/sounds.json
 *   - writes the generated clip table (GeneratedClips.java)
 *
 * Usage: node tools/gen_assets.mjs [soundFolder]
 */
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const ROOT = process.cwd();
const SOUND_DIR = process.argv[2] || process.env.FLOWERY_SOUNDS ||
  'C:/Users/burge/Downloads/PC _ Computer - Deltarune - Miscellaneous - Flowery';
const RES = path.join(ROOT, 'src/main/resources/assets/flowery');
const SOUND_OUT = path.join(RES, 'sounds');
const JAVA_OUT = path.join(ROOT, 'src/main/java/com/burge/flowery/voice/GeneratedClips.java');

const VOICE_PREFIX = 'snd_flowery_voiceclip_';
// Talking sounds (blips): not spoken lines, so they never join the chat phrase table.
const NOISE_PREFIX = 'snd_flowery_voicenoise_';
// Clips that belong to the same spoken line but were exported under different names.
const ALIAS = { hereicomesanfrandisc: 'hereicomesanfrandisco' };
// Chat phrases that were renamed for the ability set.
const PHRASE_RENAME = { jarona_orange: 'ja orange' };
// Clips that never fire from chat: the plain Jarona variants (only the move says them) and
// Mysterious Wind (only its keybind says it).
const CHAT_EXCLUDE = new Set(['jarona', 'mysterious_wind']);

fs.mkdirSync(SOUND_OUT, { recursive: true });
// Older runs wrote sounds into a nested "flowery" folder, which does not match the
// sound event ids (flowery:<key>); drop that stale folder if it is still around.
fs.rmSync(path.join(SOUND_OUT, 'flowery'), { recursive: true, force: true });
fs.mkdirSync(path.dirname(JAVA_OUT), { recursive: true });

/* ------------------------------------------------------------------ sounds */

const wavs = fs.readdirSync(SOUND_DIR).filter((f) => f.toLowerCase().endsWith('.wav')).sort();
if (wavs.length === 0) {
  throw new Error(`No .wav files found in ${SOUND_DIR}`);
}

const clips = wavs.map((file) => {
  const base = path.basename(file, path.extname(file));
  let key = base.replace(/^snd_/, '');
  let noise = false;
  if (base.startsWith(VOICE_PREFIX)) {
    key = base.slice(VOICE_PREFIX.length);
  } else if (base.startsWith(NOISE_PREFIX)) {
    key = `voicenoise_${base.slice(NOISE_PREFIX.length)}`;
    noise = true;
  }
  return { file, key, noise };
});

for (const clip of clips) {
  const out = path.join(SOUND_OUT, `${clip.key}.ogg`);
  const input = path.join(SOUND_DIR, clip.file);
  if (fs.existsSync(out) && fs.statSync(out).mtimeMs >= fs.statSync(input).mtimeMs) {
    continue;
  }
  const args = ['-y', '-v', 'error', '-i', input, '-ac', '1', '-ar', '44100'];
  try {
    execFileSync('ffmpeg', [...args, '-c:a', 'libvorbis', '-q:a', '4', out], { stdio: 'pipe' });
  } catch {
    execFileSync('ffmpeg', [...args, '-c:a', 'vorbis', '-strict', '-2', out], { stdio: 'inherit' });
  }
}
console.log(`converted ${clips.length} voiceclips -> ogg`);

const keys = clips.map((c) => c.key).sort();
const soundsJson = {};
for (const key of keys) {
  // Keys are event names inside this mod's namespace, so "wow" means flowery:wow and
  // the file must live at assets/flowery/sounds/wow.ogg.
  soundsJson[key] = { sounds: [{ name: `flowery:${key}` }] };
}
// Talking sounds that are not voiceclips, so they always need an entry of their own.
for (const key of ['voicenoise_1', 'voicenoise_2', 'voicenoise_3', 'voicenoise_loop']) {
  soundsJson[key] = { sounds: [{ name: `flowery:${key}` }] };
}
fs.writeFileSync(path.join(RES, 'sounds.json'), `${JSON.stringify(soundsJson, null, 2)}\n`);

/* ------------------------------------------------------------------ groups */

const groups = new Map();
for (const { key } of clips.filter((c) => !c.noise)) {
  const special = key.match(/^(.*)_(weak|strong)$/);
  let base;
  let kind = 'normal';
  if (special) {
    base = ALIAS[special[1]] ?? special[1];
    kind = special[2];
  } else {
    base = ALIAS[key] ?? key.replace(/\d+$/, '');
  }

  if (!groups.has(base)) {
    groups.set(base, { normal: [], weak: null, strong: null });
  }
  const group = groups.get(base);
  if (kind === 'weak') group.weak = key;
  else if (kind === 'strong') group.strong = key;
  else group.normal.push(key);
}

const variantNumber = (key) => {
  const match = key.match(/(\d+)$/);
  return match ? Number(match[1]) : 0;
};

const orderedBases = [...groups.keys()].sort();
const lines = [];
for (const base of orderedBases) {
  if (CHAT_EXCLUDE.has(base)) {
    continue;
  }
  const group = groups.get(base);
  group.normal.sort((a, b) => variantNumber(a) - variantNumber(b) || a.localeCompare(b));
  if (group.normal.length === 0) {
    if (group.weak) group.normal.push(group.weak);
    if (group.strong) group.normal.push(group.strong);
  }
  const phrase = PHRASE_RENAME[base] ?? base.replace(/_/g, ' ');
  const str = (value) => (value === null ? 'null' : `"${value}"`);
  lines.push(
    `        new Group("${phrase}", new String[]{${group.normal.map((k) => `"${k}"`).join(', ')}}, ${str(group.weak)}, ${str(group.strong)})`
  );
}

const java = `package com.burge.flowery.voice;

/** Generated by tools/gen_assets.mjs from the Deltarune sound export - do not edit by hand. */
public final class GeneratedClips {
    private GeneratedClips() {
    }

    public static final String[] ALL_KEYS = {
${keys.map((k) => `        "${k}"`).join(',\n')}
    };

    public record Group(String phrase, String[] normal, String weak, String strong) {
        public String[] candidates(boolean allLower, boolean allUpper) {
            if (allLower && weak != null) {
                return new String[]{weak};
            }
            if (allUpper && strong != null) {
                return new String[]{strong};
            }
            if (normal.length > 0) {
                return normal;
            }
            return new String[]{weak != null ? weak : strong};
        }
    }

    public static final Group[] GROUPS = {
${lines.join(',\n')}
    };
}
`;
fs.writeFileSync(JAVA_OUT, java);
console.log(`wrote ${orderedBases.length} clip groups and ${keys.length} sound keys`);

