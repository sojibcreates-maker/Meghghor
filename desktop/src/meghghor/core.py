"""মেঘঘর ডেস্কটপ: settings, language, file-type helpers, metadata and encryption.

Everything here is compatible with the Android app, so the same Telegram storage
channel works on phone and computer: captions carry the same "#mg {json}" metadata,
big files are split the same way, and locked files use the same "MGE1" format.
"""
import hashlib, hmac, json, mimetypes, os, secrets, time, uuid

APP_NAME = "মেঘঘর"
VERSION = "1.1"
STORAGE_TITLE = "মেঘঘর ☁ Storage"
STORAGE_MARK = "meghghor-storage-v1"
PART_SIZE = 1900 * 1024 * 1024           # Telegram limit is 2 GB per file
# Build-time keys from my.telegram.org. Leave 0 in the public repo: the app asks once.
API_ID = 0
API_HASH = ""

CONFIG_DIR = os.path.join(os.path.expanduser("~"), ".config", "meghghor")
CACHE_DIR = os.path.join(os.path.expanduser("~"), ".cache", "meghghor")
os.makedirs(CONFIG_DIR, exist_ok=True)
os.makedirs(CACHE_DIR, exist_ok=True)


# ---------------------------------------------------------------- settings
class Prefs:
    path = os.path.join(CONFIG_DIR, "settings.json")
    data = {}

    @classmethod
    def load(cls):
        try:
            with open(cls.path, encoding="utf-8") as f:
                cls.data = json.load(f)
        except Exception:
            cls.data = {}

    @classmethod
    def get(cls, k, d=None):
        return cls.data.get(k, d)

    @classmethod
    def put(cls, k, v):
        cls.data[k] = v
        tmp = cls.path + ".tmp"
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(cls.data, f, ensure_ascii=False, indent=1)
        os.replace(tmp, cls.path)

    @classmethod
    def api(cls):
        if API_ID:
            return API_ID, API_HASH
        return int(cls.get("apiId", 0) or 0), cls.get("apiHash", "")


Prefs.load()


def en():
    return Prefs.get("lang", "bn") == "en"


def t(bn, english):
    """Bangla first, English second: the UI shows the one the user picked."""
    return english if en() else bn


BN_DIGITS = str.maketrans("0123456789", "০১২৩৪৫৬৭৮৯")


def num(n):
    s = str(n)
    return s if en() else s.translate(BN_DIGITS)


MONTHS_BN = ["জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"]
MONTHS_EN = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]


def date(ms):
    if not ms:
        return ""
    tm = time.localtime(ms / 1000)
    m = (MONTHS_EN if en() else MONTHS_BN)[tm.tm_mon - 1]
    return f"{num(tm.tm_mday)} {m} {num(tm.tm_year)}"


def size(b):
    b = b or 0
    if b < 1024:
        return f"{b} B"
    k = b / 1024
    if k < 1024:
        return f"{k:.0f} KB"
    m = k / 1024
    if m < 1024:
        return f"{m:.1f} MB"
    return f"{m / 1024:.2f} GB"


FOLDER_EN = {"ছবি": "Photos", "ভিডিও": "Videos", "অডিও": "Audio", "ডকুমেন্ট": "Documents", "আর্কাইভ": "Archives",
             "অ্যাপ": "Apps", "অন্যান্য": "Other", "ব্যাকআপ": "Backup", "শেয়ার করা": "Shared", "নোট": "Notes"}


def folder_label(name):
    """Cloud folder names stay Bangla (so every device files the same way); English mode shows them translated."""
    return FOLDER_EN.get(name, name) if en() else name


# ---------------------------------------------------------------- file types
def mime(name):
    m, _ = mimetypes.guess_type(name)
    if not m and name.lower().endswith(".heic"):
        m = "image/heic"
    return m or "application/octet-stream"


def kind(name, m=None):
    m = (m or mime(name)).lower()
    n = name.lower()
    if m.startswith("image"):
        return "image"
    if m.startswith("video"):
        return "video"
    if m.startswith("audio"):
        return "music"
    if n.endswith(".apk"):
        return "apk"
    if n.endswith((".zip", ".rar", ".7z", ".tar", ".gz", ".xz", ".bz2", ".deb")):
        return "zip"
    if m.startswith("text") or "pdf" in m or "document" in m or "sheet" in m or "presentation" in m or "msword" in m:
        return "doc"
    return "file"


TYPE_FOLDER = {"image": "/ছবি", "video": "/ভিডিও", "music": "/অডিও", "doc": "/ডকুমেন্ট", "zip": "/আর্কাইভ", "apk": "/অ্যাপ"}


def type_folder(name):
    return TYPE_FOLDER.get(kind(name), "/অন্যান্য")


def quick_hash(path):
    """Same fingerprint as the phone: SHA-256 of size + first and last 256 KB (first 12 bytes, hex)."""
    try:
        ln = os.path.getsize(path)
        md = hashlib.sha256(str(ln).encode())
        with open(path, "rb") as f:
            b = f.read(256 * 1024)
            md.update(b)
            if ln > 256 * 1024 * 2:
                f.seek(ln - 256 * 1024)
                md.update(f.read(256 * 1024))
        return md.digest()[:12].hex()
    except Exception:
        return ""


# ---------------------------------------------------------------- metadata in captions
class Meta:
    def __init__(self):
        self.grp = ""; self.name = ""; self.folder = "/"; self.mime = ""; self.local = ""; self.hash = ""
        self.size = 0; self.mtime = 0; self.part = 1; self.parts = 1; self.enc = False; self.star = False

    @staticmethod
    def new_grp():
        return uuid.uuid4().hex[:16]

    def caption(self):
        j = {"g": self.grp, "n": self.name, "f": self.folder, "s": self.size, "m": self.mime}
        if self.parts > 1:
            j["i"] = self.part; j["c"] = self.parts
        if self.enc:
            j["e"] = 1
        if self.star:
            j["st"] = 1
        if self.mtime > 0:
            j["t"] = self.mtime
        if self.local and len(self.local) < 300:
            j["l"] = self.local
        if self.hash:
            j["h"] = self.hash
        nm = self.name if len(self.name) <= 120 else self.name[:120] + "…"
        head = ("🔒 " if self.enc else "📄 ") + nm + (f"  [{self.part}/{self.parts}]" if self.parts > 1 else "")
        js = json.dumps(j, ensure_ascii=False, separators=(",", ":"))
        cap = head + "\n📁 " + self.folder + "\n#mg " + js
        if len(cap) > 1000:
            j.pop("l", None)
            cap = head + "\n#mg " + json.dumps(j, ensure_ascii=False, separators=(",", ":"))
        return cap

    @staticmethod
    def parse(caption):
        if not caption:
            return None
        i = caption.find("#mg {")
        if i < 0:
            return None
        try:
            j = json.loads(caption[i + 4:])
            m = Meta()
            m.grp = j["g"]; m.name = j.get("n", "file"); m.folder = j.get("f", "/"); m.size = int(j.get("s", 0))
            m.mime = j.get("m", ""); m.part = int(j.get("i", 1)); m.parts = int(j.get("c", 1)); m.enc = j.get("e", 0) == 1
            m.star = j.get("st", 0) == 1; m.mtime = int(j.get("t", 0)); m.local = j.get("l", ""); m.hash = j.get("h", "")
            return m
        except Exception:
            return None

    @staticmethod
    def of(f, part):
        m = Meta()
        for k in ("grp", "name", "folder", "mime", "local", "hash", "size", "mtime", "parts", "enc", "star"):
            setattr(m, k, f.get(k) if f.get(k) is not None else getattr(m, k))
        m.part = part
        return m


# ---------------------------------------------------------------- encryption (MGE1, same as Android)
MAGIC = b"MGE1"
_key_cache = {}


def _keys(password, salt):
    k = (password, salt)
    if k not in _key_cache:
        allk = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 120000, dklen=64)
        _key_cache[k] = (allk[:32], allk[32:])
    return _key_cache[k]


def _ctr(key, iv):
    try:
        from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
        c = Cipher(algorithms.AES(key), modes.CTR(iv)).encryptor()
        return c.update
    except ImportError:  # slower pure-python fallback, bundled
        import pyaes
        ctr = pyaes.Counter(int.from_bytes(iv, "big"))
        aes = pyaes.AESModeOfOperationCTR(key, counter=ctr)
        return aes.encrypt


def _salt():
    s = Prefs.get("encSalt")
    if not s:
        s = secrets.token_bytes(16).hex()
        Prefs.put("encSalt", s)
    return bytes.fromhex(s)


def encrypt_file(src, dst, password, prog=None):
    salt, iv = _salt(), secrets.token_bytes(16)
    ek, mk = _keys(password, salt)
    enc = _ctr(ek, iv)
    mac = hmac.new(mk, iv, hashlib.sha256)
    total, done = os.path.getsize(src), 0
    with open(src, "rb") as i, open(dst, "wb") as o:
        o.write(MAGIC); o.write(salt); o.write(iv)
        while True:
            b = i.read(1 << 16)
            if not b:
                break
            e = enc(b)
            mac.update(e); o.write(e)
            done += len(b)
            if prog:
                prog(done, total)
        o.write(mac.digest())


def is_encrypted(path):
    try:
        with open(path, "rb") as f:
            return f.read(4) == MAGIC
    except Exception:
        return False


class WrongPassword(Exception):
    pass


def decrypt_file(src, dst, password):
    ln = os.path.getsize(src)
    if ln < 68:
        raise WrongPassword(t("ফাইল নষ্ট", "File damaged"))
    with open(src, "rb") as f:
        if f.read(4) != MAGIC:
            raise WrongPassword(t("এনক্রিপ্টেড ফাইল নয়", "Not an encrypted file"))
        salt, iv = f.read(16), f.read(16)
        f.seek(ln - 32); tag = f.read(32)
    ek, mk = _keys(password, salt)
    mac = hmac.new(mk, iv, hashlib.sha256)
    body = ln - 36 - 32
    with open(src, "rb") as f:
        f.seek(36); left = body
        while left > 0:
            b = f.read(min(1 << 16, left)); left -= len(b); mac.update(b)
    if not hmac.compare_digest(mac.digest(), tag):
        raise WrongPassword(t("পাসওয়ার্ড ভুল বা ফাইল নষ্ট", "Wrong password or damaged file"))
    dec = _ctr(ek, iv)
    with open(src, "rb") as f, open(dst, "wb") as o:
        f.seek(36); left = body
        while left > 0:
            b = f.read(min(1 << 16, left)); left -= len(b); o.write(dec(b))
