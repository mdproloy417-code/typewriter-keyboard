# Typewriter Keyboard (Android)

A typewriter-style keyboard: round keys, a paper strip with a sliding carriage, typewriter sounds,
English + Bangla phonetic (Avro style).

## Build
1. Open this folder in Android Studio (Koala or newer). Accept the Gradle/AGP upgrade suggestions if shown.
2. Run on a phone or emulator (minSdk 24).
3. In the app: **Enable keyboard** -> turn on "Typewriter Keyboard", then **Choose keyboard**.

## Bangla phonetic cheatsheet
- `ami` -> আমি, `bangla` -> বাংলা, `kOra` -> কোরা, `kot` -> কত
- Capitals are different sounds: `T` ট, `Th` ঠ, `D` ড, `N` ণ, `S` শ, `Sh` ষ, `R` ড়, `Ng` ঙ, `ng` ং
- `o` is the silent inherent vowel (kot = কত), `O` is ো, `oi` ৈ, `ou` ৌ, `rri` ৃ
- Consonants typed together join: `ktr` -> ক্তর. `Z` = ্য, `w` after a consonant = ্ব
- Shift is one-shot: tap Shift, then a letter.

## Files
- `TypewriterIME.kt` input method service (composing text, editor actions)
- `TypewriterKeyboardView.kt` canvas keyboard, carriage and hammer animation
- `Phonetic.kt` Latin -> Bangla converter
- `Sounder.kt` click, space, slide and bell sounds generated in code

Not yet built or run on a device. Expect to fix small compile or layout issues on first build.
