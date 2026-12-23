# মেঘঘর ডেস্কটপ (Meghghor Desktop) 1.0

আপনার নিজের Telegram-এ আনলিমিটেড ক্লাউড — Deepin / UOS / Ubuntu / Debian-এর জন্য।
Developed by Md Sojib Hossain · Open source · No ads

## ইনস্টল (Deepin)
1. `meghghor_1.0_all.deb` ফাইলে ডাবল-ক্লিক করুন → Deepin Package Installer → Install।
   অথবা টার্মিনালে: `sudo apt install ./meghghor_1.0_all.deb`
2. লঞ্চার থেকে "মেঘঘর" খুলুন।
3. প্রথমবার API ID ও API Hash দিন (my.telegram.org → API development tools), তারপর ফোন নম্বর → কোড।

প্রয়োজনীয় প্যাকেজ (apt নিজেই বসাবে): python3, python3-pyqt5, python3-cryptography।

## ফোনের অ্যাপের সাথে
একই Telegram চ্যানেল "মেঘঘর ☁ Storage" ব্যবহার করে, ক্যাপশনের মেটাডেটা, ফাইল ভাগ করা (১.৯ GB) ও এনক্রিপশন (MGE1, AES-256) হুবহু এক।
তাই ফোনে রাখা ফাইল কম্পিউটারে দেখা যায়, আর উল্টোটাও। লক করা ফাইল খুলতে দুই জায়গায় একই পাসওয়ার্ড দিন।

## সোর্স থেকে চালানো
`python3 src/meghghor/__main__.py`
.deb বানাতে: `./build-deb.sh`
স্ক্রিনশট টেস্ট (Telegram ছাড়া): `python3 test/shots.py bn light`

রিলিজ বিল্ডে API কী বসাতে চাইলে `src/meghghor/core.py`-তে `API_ID`/`API_HASH` দিন (পাবলিক রিপোতে 0 রাখুন)।
