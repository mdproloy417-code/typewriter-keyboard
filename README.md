# Typewriter Keyboard (Android)

Typewriter-style keyboard: round keys, paper strip with a sliding carriage, typewriter sounds,
English + Bangla phonetic (Avro style). 3 free themes, 6 premium themes unlocked with a code.

## Build (no PC needed)
Push to GitHub. The `Build APK` workflow builds `app-debug.apk` (Actions -> latest run -> Artifacts).

## Premium themes
- Prices and theme colours: `Themes.kt`. Payment numbers: `Config.kt`.
- Customer pays by bKash/Nagad, sends their Device ID. You generate a code with the
  code generator page and send it back. They enter it under "Enter code".
- Set a GitHub secret `LICENSE_SECRET` (repo Settings -> Secrets and variables -> Actions).
  The same secret is typed into the code generator. Without the secret, no code works.
- This is a soft lock. Real protection needs a server or Google Play Billing.

## Bangla phonetic
`ami` আমি, `bangla` বাংলা, `kOra` কোরা, `kot` কত. `T` ট `D` ড `N` ণ `S` শ `Sh` ষ `R` ড় `Ng` ঙ `ng` ং.
`o` silent vowel, `O` ো. Consonants typed together join. `Z` ্য, `w` after a consonant ্ব.
