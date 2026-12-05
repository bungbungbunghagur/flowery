// Recolours a player skin into Flowery's Omega skin: hues pulled towards gold and green,
// colours made stronger, shading kept exactly as it was. One-off asset script.
import { readFileSync, writeFileSync } from "node:fs";
import { inflateSync, deflateSync } from "node:zlib";

const [, , input, output] = process.argv;

const file = readFileSync(input);
let pos = 8;
let width = 0, height = 0, bitDepth = 0, colorType = 0;
let palette = null;
let transparency = null;
const idat = [];
while (pos < file.length) {
  const len = file.readUInt32BE(pos);
  const type = file.toString("ascii", pos + 4, pos + 8);
  const body = file.subarray(pos + 8, pos + 8 + len);
  if (type === "IHDR") {
    width = body.readUInt32BE(0);
    height = body.readUInt32BE(4);
    bitDepth = body[8];
    colorType = body[9];
  } else if (type === "PLTE") {
    palette = body;
  } else if (type === "tRNS") {
    transparency = body;
  } else if (type === "IDAT") {
    idat.push(body);
  } else if (type === "IEND") {
    break;
  }
  pos += 12 + len;
}

const paletteImage = colorType === 3;
const channels = colorType === 6 ? 4 : colorType === 2 ? 3 : paletteImage ? 1 : 0;
if (!channels || bitDepth !== 8) {
  throw new Error(`unsupported png (colorType ${colorType}, bitDepth ${bitDepth})`);
}

const raw = inflateSync(Buffer.concat(idat));
const stride = width * channels;
const source = Buffer.alloc(height * stride);

// Undo the per-row filters.
let offset = 0;
for (let y = 0; y < height; y++) {
  const filter = raw[offset++];
  const line = raw.subarray(offset, offset + stride);
  offset += stride;
  const prevStart = (y - 1) * stride;
  const curStart = y * stride;
  for (let x = 0; x < stride; x++) {
    const a = x >= channels ? source[curStart + x - channels] : 0;
    const b = y > 0 ? source[prevStart + x] : 0;
    const c = y > 0 && x >= channels ? source[prevStart + x - channels] : 0;
    let v = line[x];
    if (filter === 1) v = (v + a) & 0xff;
    else if (filter === 2) v = (v + b) & 0xff;
    else if (filter === 3) v = (v + ((a + b) >> 1)) & 0xff;
    else if (filter === 4) {
      const p = a + b - c;
      const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
      v = (v + (pa <= pb && pa <= pc ? a : pb <= pc ? b : c)) & 0xff;
    } else if (filter !== 0) {
      throw new Error(`unknown filter ${filter}`);
    }
    source[curStart + x] = v;
  }
}

// Everything from here on works on plain RGBA.
const pixels = Buffer.alloc(width * height * 4);
for (let i = 0; i < width * height; i++) {
  const o = i * 4;
  if (paletteImage) {
    if (!palette) throw new Error("palette png without a palette");
    const index = source[i];
    pixels[o] = palette[index * 3];
    pixels[o + 1] = palette[index * 3 + 1];
    pixels[o + 2] = palette[index * 3 + 2];
    pixels[o + 3] = transparency && index < transparency.length ? transparency[index] : 255;
  } else {
    pixels[o] = source[i * channels];
    pixels[o + 1] = source[i * channels + 1];
    pixels[o + 2] = source[i * channels + 2];
    pixels[o + 3] = channels === 4 ? source[i * channels + 3] : 255;
  }
}

function rgbToHsl(r, g, b) {
  r /= 255; g /= 255; b /= 255;
  const max = Math.max(r, g, b), min = Math.min(r, g, b);
  const l = (max + min) / 2;
  if (max === min) return [0, 0, l];
  const d = max - min;
  const s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
  let h;
  if (max === r) h = (g - b) / d + (g < b ? 6 : 0);
  else if (max === g) h = (b - r) / d + 2;
  else h = (r - g) / d + 4;
  return [h / 6, s, l];
}

function hslToRgb(h, s, l) {
  if (s === 0) {
    const v = Math.round(l * 255);
    return [v, v, v];
  }
  const q = l < 0.5 ? l * (1 + s) : l + s - l * s;
  const p = 2 * l - q;
  const channel = (t) => {
    t = (t + 1) % 1;
    if (t < 1 / 6) return p + (q - p) * 6 * t;
    if (t < 1 / 2) return q;
    if (t < 2 / 3) return p + (q - p) * (2 / 3 - t) * 6;
    return p;
  };
  return [channel(h + 1 / 3), channel(h), channel(h - 1 / 3)].map((v) => Math.round(v * 255));
}

for (let o = 0; o < pixels.length; o += 4) {
  if (pixels[o + 3] === 0) {
    continue;
  }
  const [h, s, l] = rgbToHsl(pixels[o], pixels[o + 1], pixels[o + 2]);
  // Pull every colour towards the yellow end of the wheel, so blues turn green and skin turns gold.
  const hue = (h * 0.35 + 0.13) % 1;
  const sat = Math.min(1, s * 1.25 + 0.08);
  const light = Math.min(1, l * 1.04 + 0.02);
  const [r, g, b] = hslToRgb(hue, sat, light);
  pixels[o] = r;
  pixels[o + 1] = g;
  pixels[o + 2] = b;
}

// Re-encode as RGBA with filter 0 on every row.
const outStride = width * 4;
const rawOut = Buffer.alloc(height * (outStride + 1));
for (let y = 0; y < height; y++) {
  rawOut[y * (outStride + 1)] = 0;
  pixels.copy(rawOut, y * (outStride + 1) + 1, y * outStride, (y + 1) * outStride);
}
const compressed = deflateSync(rawOut, { level: 9 });

const crcTable = (() => {
  const table = new Int32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    table[n] = c;
  }
  return table;
})();

function crc32(buf) {
  let c = -1;
  for (const byte of buf) c = crcTable[(c ^ byte) & 0xff] ^ (c >>> 8);
  return (c ^ -1) >>> 0;
}

function chunk(type, body) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(body.length);
  const typed = Buffer.concat([Buffer.from(type, "ascii"), body]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(typed));
  return Buffer.concat([len, typed, crc]);
}

const ihdr = Buffer.alloc(13);
ihdr.writeUInt32BE(width, 0);
ihdr.writeUInt32BE(height, 4);
ihdr[8] = 8;
ihdr[9] = 6;
const png = Buffer.concat([
  Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
  chunk("IHDR", ihdr),
  chunk("IDAT", compressed),
  chunk("IEND", Buffer.alloc(0)),
]);
writeFileSync(output, png);
console.log(`wrote ${output} (${width}x${height}, ${png.length} bytes)`);
