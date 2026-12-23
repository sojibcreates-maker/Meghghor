<p align="center"><img src="desktop/src/meghghor/assets/meghghor.png" width="96" alt="Meghghor"></p>
<h1 align="center">মেঘঘর · Meghghor</h1>
<p align="center"><b>আপনার নিজের Telegram-এ আনলিমিটেড, প্রাইভেট ক্লাউড</b><br>Unlimited, private cloud storage in your own Telegram — for Android and Linux.</p>
<p align="center">Developed by <b>Md Sojib Hossain</b> · Open source (MIT) · No ads · No server</p>

---

## কী করে
মেঘঘর আপনার Telegram অ্যাকাউন্টে একটি প্রাইভেট চ্যানেল ("মেঘঘর ☁ Storage") বানিয়ে সেখানে ফাইল রাখে। কোনো আলাদা সার্ভার নেই, ফাইল শুধু আপনার Telegram-এ থাকে। ফোন আর কম্পিউটার একই ক্লাউড দেখে।

- আনলিমিটেড স্টোরেজ, ২ GB-র বড় ফাইল নিজে থেকে ভাগ করে রাখে
- ছবি, ভিডিও, ডকুমেন্ট… ধরন অনুযায়ী নিজে থেকে ফোল্ডারে সাজায়
- অটো ব্যাকআপ (গ্যালারি / বাছাই করা ফোল্ডার)
- AES-256 এনক্রিপশন (ফোন ও কম্পিউটারে একই পাসওয়ার্ড)
- রিসাইকেল বিন, স্টার, সার্চ, ফিল্টার
- ভেতরেই ফাইল দেখা: ছবি, ভিডিও, অডিও, PDF, টেক্সট/কোড, Word, Excel, CSV, ZIP
- বাংলা / English, লাইট / ডার্ক থিম
- অ্যাপের ভেতর থেকেই আপডেট (GitHub Releases)

## ডাউনলোড
[**Releases**](https://github.com/sojibcreates-maker/Meghghor/releases) পেজ থেকে:
- **Android**: `Meghghor-v2.x.apk` (Android 8+)
- **Linux** (Deepin, UOS, Ubuntu, Debian): `meghghor_1.x_all.deb` → ডাবল-ক্লিক করে Install, অথবা `sudo apt install ./meghghor_1.x_all.deb`

প্রথমবার Telegram API ID ও API Hash লাগবে (ফ্রি, [my.telegram.org](https://my.telegram.org/apps) → API development tools), তারপর ফোন নম্বর → Telegram-এ আসা কোড।

## স্ক্রিনশট (Linux)
<img src="docs/screenshots/desktop-home.png" width="49%"> <img src="docs/screenshots/desktop-dark.png" width="49%">
<img src="docs/screenshots/desktop-viewer.png" width="49%"> <img src="docs/screenshots/desktop-developer.png" width="49%">

## প্রজেক্টের গঠন
| ফোল্ডার | কী আছে |
|---|---|
| `android/` | Android অ্যাপ (Java, Gradle ছাড়া; TDLib) · `build.sh` |
| `desktop/` | Linux অ্যাপ (Python 3 + PyQt5 + Telethon) · `build-deb.sh` |

### Android বিল্ড
`android/build.sh` Android SDK build-tools (aapt2, d8, zipalign, apksigner), android-34 platform আর JDK 17 ব্যবহার করে। TDLib-এর নেটিভ `.so` ফাইল (arm64-v8a, armeabi-v7a) রিপোতে নেই (বড়); [tdlibx/td](https://jitpack.io/#tdlibx/td) 1.8.56 থেকে `android/jni/`-তে রাখুন।

### Linux চালানো ও বিল্ড
```bash
sudo apt install python3-pyqt5 python3-pyqt5.qtmultimedia python3-cryptography poppler-utils
python3 desktop/src/meghghor/__main__.py     # সরাসরি চালান
./desktop/build-deb.sh                       # .deb বানান
```

### নিজের API কী দিয়ে রিলিজ
পাবলিক কোডে `API_ID = 0` থাকে, তাই অ্যাপ প্রথমবার কী চায়। নিজের রিলিজে `android/.../Config.java` ও `desktop/src/meghghor/core.py`-তে নিজের কী বসাতে পারেন। কী কখনো পাবলিক রিপোতে কমিট করবেন না।

### আপডেট সিস্টেম
অ্যাপ এই রিপোর Releases দেখে। Android রিলিজের ট্যাগ `android-vX.Y` (সাথে `.apk`), Linux রিলিজের ট্যাগ `desktop-vX.Y` (সাথে `.deb`)। প্রতিটি APK একই সাইনিং কী দিয়ে সাইন করা হতে হবে।

## লাইসেন্স
MIT © 2026 Md Sojib Hossain
