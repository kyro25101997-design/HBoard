/**
 * HBoard / Web Myanmar Unicode Normalizer & Syllable Reorderer
 * Zero-dependency JS utility for fixing common typing/order mistakes.
 */

const MYANMAR_RANGES = {
  consonant: "\u1000-\u1021",
  independentVowel: "\u1023-\u1027\u1029\u102A",
  medialYa: "\u103B",
  medialRa: "\u103C",
  medialWa: "\u103D",
  medialHa: "\u103E",
  // Vowels & signs (excluding dotBelow and visarga so they can be ordered cleanly)
  vowels: "\u102B-\u1032\u1036\u1037",
  asat: "\u103A",
  virama: "\u1039",
  dotBelow: "\u1037",
  visarga: "\u1038",
  anusvara: "\u1036",
  toneMarks: "\u1037\u1038",
};

// Common Zawgyi -> Unicode quick-check helper (for obvious legacy glyphs)
const ZAWGYI_QUICK_MAP = new Map([
  ["\u1031\u103C", "\u103C\u1031"], // ေြ -> ြေ
  ["\u1031\u103B", "\u103B\u1031"], // ေျ -> ျေ
  ["\u1025\u103A", "\u1009"],       // ဥ် -> ဉ် fallback guard
]);

/**
 * Removes duplicate combining marks and cleans stray invisible characters.
 */
function cleanDuplicateMarks(text) {
  return text
    // Remove ZWJ / ZWNJ if accidentally duplicated
    .replace(/[\u200B-\u200D\uFEFF]+/g, (m) => (m.includes("\u200C") ? "\u200C" : ""))
    // Collapse repeated identical combining marks (e.g. ့့်် -> ့်, ္္ -> ္)
    .replace(/([\u102B-\u103E\u1056-\u1059])\1+/g, "$1")
    // Fix common typed order: e.g. ေ followed by medial (ျ/ြ/ွ/ှ) -> medial before ေ
    .replace(/\u1031([\u103B-\u103E]+)/g, "$1\u1031")
    // Fix dotBelow (့) placed before vowel/asat inside same syllable tail
    .replace(/(\u1037)([\u102B-\u1032\u1036\u103A])/g, "$2$1");
}

/**
 * Reorders medials, virama stacks, asat, vowels, and tone marks inside a syllable.
 * Note: Handles most everyday typing permutations; complex Pali/Sanskrit stacks
 * should still be verified against a linguistic test corpus.
 */
function reorderSyllable(syllable) {
  // Extract leading base consonant or independent vowel
  const baseMatch = syllable.match(/^([\u1000-\u1021\u1023-\u102A])(.*)$/s);
  if (!baseMatch) return cleanDuplicateMarks(syllable);

  const base = baseMatch[1];
  let rest = baseMatch[2];

  // Pull out stacked consonant clusters (္ + consonant + optional asat)
  const stacks = [];
  rest = rest.replace(/\u1039[\u1000-\u1021](?:\u103A)?/g, (match) => {
    stacks.push(match);
    return "";
  });

  // Extract medials in canonical order: Ya (ျ), Ra (ြ), Wa (ွ), Ha (ှ)
  const medials = [];
  for (const m of ["\u103B", "\u103C", "\u103D", "\u103E"]) {
    if (rest.includes(m)) {
      medials.push(m);
      rest = rest.replaceAll(m, "");
    }
  }

  // Extract asat (်) if attached to base/medial
  let hasAsat = false;
  if (rest.includes("\u103A") && stacks.length === 0) {
    hasAsat = true;
    rest = rest.replaceAll("\u103A", "");
  }

  // Extract vowels & anusvara (excluding ့ and း)
  const vowels = [];
  for (const v of ["\u1031", "\u102B", "\u102C", "\u102D", "\u102E", "\u102F", "\u1030", "\u1032", "\u1036"]) {
    if (rest.includes(v)) {
      vowels.push(v);
      rest = rest.replaceAll(v, "");
    }
  }

  // Extract tone marks: dotBelow (့) then visarga (း)
  const tones = [];
  if (rest.includes("\u1037")) {
    tones.push("\u1037");
    rest = rest.replaceAll("\u1037", "");
  }
  if (rest.includes("\u1038")) {
    tones.push("\u1038");
    rest = rest.replaceAll("\u1038", "");
  }

  // Keep any remaining unusual characters at the end instead of dropping data
  const leftover = cleanDuplicateMarks(rest);

  return (
    base +
    medials.join("") +
    stacks.join("") +
    (hasAsat ? "\u103A" : "") +
    vowels.join("") +
    tones.join("") +
    leftover
  );
}

/**
 * Main entry point: normalizes an entire Myanmar Unicode string.
 */
export function normalizeMyanmarText(input) {
  if (!input) return "";

  let text = input.normalize("NFC");

  for (const [from, to] of ZAWGYI_QUICK_MAP) {
    text = text.replaceAll(from, to);
  }

  // Split roughly by consonant boundaries while preserving spaces, digits, punctuation, and English
  const syllablePattern =
    /(?:[\u1000-\u1021\u1023-\u102A](?:[\u1039][\u1000-\u1021]|[\u102B-\u103E\u1056-\u1059])*)/g;

  return text.replace(syllablePattern, (match) => reorderSyllable(match));
}

// --- Live Input Guard (for <input> / <textarea> / IME composing) ---
export function attachMyanmarInputGuard(element, { live = false } = {}) {
  if (!element) return;

  const apply = (isComposing = false) => {
    if (isComposing) return; // Don't fight active IME composition mid-syllable
    const start = element.selectionStart ?? element.value.length;
    const before = element.value;
    const after = normalizeMyanmarText(before);

    if (before !== after) {
      element.value = after;
      const diff = after.length - before.length;
      const nextPos = Math.max(0, start + diff);
      element.setSelectionRange?.(nextPos, nextPos);
    }
  };

  let composing = false;
  element.addEventListener("compositionstart", () => {
    composing = true;
  });
  element.addEventListener("compositionend", () => {
    composing = false;
    apply(false);
  });
  element.addEventListener("input", () => {
    if (live) apply(composing);
  });
  element.addEventListener("blur", () => apply(false));
}
