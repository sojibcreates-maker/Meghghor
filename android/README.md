# মেঘঘর (Meghghor) — Telegram Cloud for Android

Unlimited cloud storage and photo backup in your **own Telegram account**. Open source, no ads, every feature free.
Developed by **Md Sojib Hossain**.

## What's new in 2.0
- Fixed: round top-bar buttons stretching over the whole screen (icons now measure themselves)
- Bangla / English switch, 10 themes (Light, Dark, AMOLED, Glass, Ocean, Rose, Forest, Lavender, Sunset, System)
- Welcome slideshow on open (first launch, or every launch if chosen)
- Megh AI: built-in assistant for this app (offline Bangla/English understanding of app tasks + file search; optional free Gemini key for open questions, briefed with the app manual and live stats)
- Cloud Notes, Recent files on Home
- Faster: recycled gallery rows, file listing off the main thread, cached folder stats, only the visible tab refreshes

## Features
- Telegram login with phone number + code (and 2-step password), via TDLib
- Private storage channel created automatically ("মেঘঘর ☁ Storage")
- Cloud drive: folders with colours, grid/list, search, filters (photos, videos, docs, audio, starred, locked), star, rename, move, recycle bin
- Smart organising: top-level uploads go into ছবি / ভিডিও / ডকুমেন্ট / অডিও / আর্কাইভ / অ্যাপ automatically
- Auto backup of chosen folders (Camera, Screenshots, WhatsApp, Download…), Wi-Fi only, charging only, 1h/6h/24h schedule, no duplicates
- Files bigger than 2 GB are split and re-joined automatically
- Private Vault: optional AES-256-CTR + HMAC-SHA256 encryption before upload, app PIN lock
- Index lives in message captions, so a new phone gets everything back with one sync
- Gallery timeline (phone / cloud) with backup badges, "free up space" for backed-up photos
- File manager: browse, open, share, rename, copy, move, zip/unzip, delete, upload whole folders
- Tools: storage analyzer, large files, duplicates, empty folders, cache cleaner, upload queue with retry/pause
- Share any file from another app → "মেঘঘরে রাখুন"
- Themes: light (default), dark, glass, system

## Telegram API keys
Get `api_id` and `api_hash` at https://my.telegram.org → API development tools.
- Public repo: keep `API_ID = 0` in `Config.java`; the app asks for keys once on first launch.
- Release build: put your keys in `Config.java` and users only see phone + code login.

## Build
Pure Java, no Gradle. Uses TDLib 1.8.56 (`libs/tdlib.jar` + `jni/*/libtdjni.so`, from tdlibx/td).
See `buildmg.sh` (aapt2 → javac → d8 → zip native libs → zipalign → apksigner). minSdk 26, targetSdk 34.

TDLib is licensed under the Boost Software License. Meghghor is not affiliated with Telegram.
