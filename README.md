# SolWhale PassGen

**SolWhale PassGen** (`com.solwhalelabs.passgen`) is an offline Android password, passphrase and token generator built in Kotlin and Jetpack Compose.

## Features
- **Password:** `java.security.SecureRandom` passwords from 8 to 128 characters (default 20). Toggles for uppercase, lowercase, digits and symbols, plus exclusion of ambiguous characters (`0 O o 1 l I |`). At least one character from each enabled set is placed, then shuffled with Fisher–Yates. At least one character set always stays on. Shows entropy in bits and an offline crack-time estimate at 100 billion guesses per second.
- **Passphrase:** Diceware-style phrases from a bundled offline wordlist of 2,048 distinct lowercase English words (`assets/wordlist.txt`), 3 to 10 words (default 5), separators `-`, `.`, `_`, space or none, with optional capitalised words and an appended random digit. Shows entropy and crack time.
- **Tokens:** 256-bit hex key, 512-bit hex key, Base64URL token (256-bit, 43 characters, no padding), UUID v4, and numeric PINs of 4, 6 or 8 digits.
- **Copy and clipboard:** one-tap Copy marks the clip as sensitive on Android 13+ (`EXTRA_IS_SENSITIVE`). Optional 30-second auto-wipe with live countdown and a Wipe Now button; the clipboard is only cleared if it still holds the copied value.
- **Device controls:** Block screenshots (`FLAG_SECURE`, on by default) and Auto-wipe clipboard (30s, on by default).

## Permissions and storage
- Zero declared permissions: no `INTERNET`, no network state, no runtime permissions.
- No history is written to disk; generated values live only in memory. `allowBackup="false"`.

## Build
```bash
./gradlew clean testReleaseUnitTest bundleRelease assembleRelease
```

Release signing reads `PLAY_KEYSTORE_FILE`, `PLAY_KEYSTORE_PASSWORD`, `PLAY_KEY_ALIAS`, and `PLAY_KEY_PASSWORD` from environment variables.

Privacy Policy: https://solwhalelabs.com/privacy/  
Support: hello@solwhalelabs.com

© 2026 SolWhale Labs.
