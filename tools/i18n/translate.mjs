// Machine-draft translations for HabitFlow UI strings (English key -> localized value).
// Usage: node tools/i18n/translate.mjs [langCodes...]
// Reads tools/i18n/keys.json, writes app/src/main/assets/i18n/<code>.json.
// Uses the public translate.googleapis.com gtx endpoint; output is a draft that needs native review.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..', '..');
const keys = JSON.parse(fs.readFileSync(path.join(ROOT, 'tools/i18n/keys.json'), 'utf8'));
const OUT_DIR = path.join(ROOT, 'app/src/main/assets/i18n');
const LANGS = process.argv.slice(2).length
  ? process.argv.slice(2)
  : ['es', 'de', 'pt', 'hi', 'vi', 'ar', 'fr', 'id', 'fil', 'th', 'zh', 'ja', 'ko', 'it', 'nl', 'tr'];
const BATCH = 20;
const PLACEHOLDER = /\{(\d+)\}/g;

const googleCode = (tl) => (tl === 'zh' ? 'zh-CN' : tl);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const placeholders = (s) => [...s.matchAll(PLACEHOLDER)].map((m) => m[1]).sort().join(',');

async function request(text, tl, attempt = 0) {
  const url =
    'https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&dt=t&tl=' +
    encodeURIComponent(googleCode(tl)) +
    '&q=' +
    encodeURIComponent(text);
  try {
    const res = await fetch(url, { headers: { 'User-Agent': 'Mozilla/5.0' } });
    if (!res.ok) throw new Error('HTTP ' + res.status);
    const data = await res.json();
    if (!Array.isArray(data?.[0])) throw new Error('unexpected response');
    return data[0].map((seg) => seg[0]).join('');
  } catch (e) {
    if (attempt >= 3) throw e;
    await sleep(800 * (attempt + 1));
    return request(text, tl, attempt + 1);
  }
}

function guardPlaceholders(source, translated) {
  const want = placeholders(source);
  if (placeholders(translated) === want) return translated;
  return null;
}

async function translateOne(key, tl) {
  const sentinels = [];
  const shielded = key.replace(PLACEHOLDER, (_, n) => {
    sentinels.push(n);
    return `⟦${n}⟧`;
  });
  let out = await request(shielded, tl);
  out = out.replace(/⟦\s*(\d+)\s*⟧/g, (_, n) => `{${n}}`);
  out = out.replace(/\s+/g, ' ').trim();
  const guarded = guardPlaceholders(key, out);
  if (guarded != null) return { text: guarded, repaired: true };
  return { text: key, failed: true };
}

async function translateBatch(batch, tl) {
  const joined = batch.join('\n');
  let raw;
  try {
    raw = await request(joined, tl);
  } catch {
    return null;
  }
  let parts = raw.split('\n').map((s) => s.trim());
  // Google sometimes drops blank trailing lines or merges short keys; only accept exact counts.
  if (parts.length !== batch.length) return null;
  const results = [];
  let repaired = 0;
  for (let i = 0; i < batch.length; i++) {
    if (batch[i] === '') {
      results.push('');
      continue;
    }
    const guarded = guardPlaceholders(batch[i], parts[i]);
    results.push(guarded);
  }
  return { results, repaired };
}

async function translateLang(tl) {
  const map = {};
  let repaired = 0;
  let failed = 0;
  for (let i = 0; i < keys.length; i += BATCH) {
    const batch = keys.slice(i, i + BATCH);
    const batched = await translateBatch(batch, tl);
    await sleep(120);
    if (batched) {
      for (let j = 0; j < batch.length; j++) {
        let value = batched.results[j];
        if (value == null) {
          const one = await translateOne(batch[j], tl);
          if (one.failed) failed++;
          if (one.repaired) repaired++;
          value = one.text;
          await sleep(60);
        }
        map[batch[j]] = value;
      }
    } else {
      for (const key of batch) {
        const one = await translateOne(key, tl);
        if (one.failed) failed++;
        if (one.repaired) repaired++;
        map[key] = one.text;
        await sleep(80);
      }
    }
    process.stdout.write(`\r${tl}: ${Math.min(i + BATCH, keys.length)}/${keys.length}   `);
  }
  process.stdout.write('\n');
  const overridePath = path.join(ROOT, 'tools/i18n/overrides', `${tl}.json`);
  const overrides = fs.existsSync(overridePath)
    ? JSON.parse(fs.readFileSync(overridePath, 'utf8'))
    : {};
  const ordered = {};
  for (const k of keys) ordered[k] = overrides[k] ?? map[k] ?? k;
  fs.mkdirSync(OUT_DIR, { recursive: true });
  fs.writeFileSync(path.join(OUT_DIR, `${tl}.json`), JSON.stringify(ordered, null, 1) + '\n', 'utf8');
  console.log(`${tl}: ${Object.keys(ordered).length} keys, repaired=${repaired}, failed(fallback to English)=${failed}`);
  return { tl, repaired, failed };
}

const summary = [];
for (const tl of LANGS) summary.push(await translateLang(tl));
console.log('\nSummary:', JSON.stringify(summary));
