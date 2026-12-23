"""Telegram side: login, the storage channel, sync, upload, download, edit, delete.

Telethon runs on its own asyncio loop in a background thread; the UI calls
`cloud.run(coro, done)` and gets the result back on the Qt main thread.
"""
import asyncio, os, shutil, threading, time, traceback
from .core import (Prefs, Meta, CONFIG_DIR, CACHE_DIR, STORAGE_TITLE, STORAGE_MARK, PART_SIZE, t, mime, type_folder,
                   quick_hash, encrypt_file, decrypt_file, is_encrypted, VERSION)
from .db import Db


class Job:
    """One upload or download in the transfer list."""
    _n = 0

    def __init__(self, kind, name, path=None, folder="/", f=None, dest=None, auto=False):
        Job._n += 1
        self.id = Job._n; self.kind = kind; self.name = name; self.path = path; self.folder = folder
        self.f = f; self.dest = dest; self.auto = auto
        self.status = "wait"; self.progress = 0.0; self.label = ""; self.err = ""


class Cloud:
    def __init__(self, bridge):
        self.bridge = bridge                 # Qt object that delivers callbacks on the main thread
        self.db = Db()
        self.loop = asyncio.new_event_loop()
        self.client = None
        self.chat = None
        self.me = None
        self.jobs = []
        self._wake = None
        threading.Thread(target=self._run_loop, daemon=True).start()

    # ------------------------------------------------------------ plumbing
    def _run_loop(self):
        asyncio.set_event_loop(self.loop)
        self._wake = asyncio.Event()
        self.loop.create_task(self._worker())
        self.loop.run_forever()

    def run(self, coro, done=None):
        """Run a coroutine on the Telegram thread; done(result, error) runs on the UI thread."""
        fut = asyncio.run_coroutine_threadsafe(coro, self.loop)

        def finished(fu):
            try:
                r, e = fu.result(), None
            except Exception as ex:
                r, e = None, self.explain(ex)
            if done:
                self.bridge.call(lambda: done(r, e))
        fut.add_done_callback(finished)

    @staticmethod
    def explain(ex):
        n = type(ex).__name__
        msg = {
            "PhoneCodeInvalidError": t("কোড ভুল", "Wrong code"),
            "PhoneCodeExpiredError": t("কোডের মেয়াদ শেষ, আবার পাঠান", "Code expired, send again"),
            "PasswordHashInvalidError": t("পাসওয়ার্ড ভুল", "Wrong password"),
            "PhoneNumberInvalidError": t("নম্বর সঠিক নয়", "Invalid number"),
            "ApiIdInvalidError": t("API ID/Hash ভুল", "Wrong API ID/Hash"),
            "FloodWaitError": t("অনেকবার চেষ্টা হয়েছে, কিছুক্ষণ পরে আবার করুন", "Too many attempts, try again later"),
            "WrongPassword": str(ex),
        }.get(n)
        return msg or (str(ex) or n)

    # ------------------------------------------------------------ login
    async def connect(self):
        from telethon import TelegramClient
        api_id, api_hash = Prefs.api()
        if not api_id:
            return "keys"
        if self.client is None:
            self.client = TelegramClient(os.path.join(CONFIG_DIR, "telegram"), api_id, api_hash,
                                         device_model="Meghghor Desktop", system_version="Linux", app_version=VERSION,
                                         lang_code="bn" if Prefs.get("lang", "bn") == "bn" else "en")
        if not self.client.is_connected():
            await self.client.connect()
        if await self.client.is_user_authorized():
            self.me = await self.client.get_me()
            return "ready"
        return "phone"

    async def send_code(self, phone):
        self.phone = phone
        r = await self.client.send_code_request(phone)
        self.code_hash = r.phone_code_hash
        return type(r.type).__name__

    async def sign_in(self, code):
        from telethon.errors import SessionPasswordNeededError
        try:
            await self.client.sign_in(self.phone, code, phone_code_hash=self.code_hash)
        except SessionPasswordNeededError:
            return "password"
        self.me = await self.client.get_me()
        return "ready"

    async def check_password(self, pw):
        await self.client.sign_in(password=pw)
        self.me = await self.client.get_me()
        return "ready"

    async def logout(self):
        try:
            await self.client.log_out()
        finally:
            self.client = None; self.chat = None; self.me = None
            Prefs.put("chat", 0)
        return True

    # ------------------------------------------------------------ storage channel
    async def channel(self):
        if self.chat is not None:
            return self.chat
        from telethon.tl.functions.channels import CreateChannelRequest
        cid = Prefs.get("chat", 0)
        if cid:
            try:
                self.chat = await self.client.get_entity(cid)
                return self.chat
            except Exception:
                pass
        async for d in self.client.iter_dialogs():
            if d.is_channel and d.name == STORAGE_TITLE:
                self.chat = d.entity; Prefs.put("chat", d.entity.id)
                return self.chat
        r = await self.client(CreateChannelRequest(title=STORAGE_TITLE, about=STORAGE_MARK + " · " +
                                                   t("মেঘঘর অ্যাপের ফাইল। এই চ্যানেল মুছবেন না।", "Meghghor app files. Do not delete this channel."),
                                                   megagroup=False))
        self.chat = r.chats[0]; Prefs.put("chat", self.chat.id)
        return self.chat

    # ------------------------------------------------------------ sync
    async def sync(self, prog=None):
        ch = await self.channel()
        groups, parts = {}, {}
        n = 0
        async for m in self.client.iter_messages(ch):
            n += 1
            if prog and n % 200 == 0:
                self.bridge.call(lambda n=n: prog(n))
            if not m.media or not m.file:
                continue
            meta = Meta.parse(m.message or "")
            if meta is None:     # added by hand in Telegram
                meta = Meta(); meta.grp = f"tg{m.id}"; meta.name = m.file.name or f"file_{m.id}{m.file.ext or ''}"
                meta.mime = m.file.mime_type or mime(meta.name); meta.folder = "/Telegram"; meta.size = m.file.size or 0
            f = groups.get(meta.grp)
            if f is None:
                f = {"grp": meta.grp, "name": meta.name, "folder": meta.folder, "size": meta.size, "mime": meta.mime,
                     "date": int(m.date.timestamp() * 1000), "star": int(meta.star), "enc": int(meta.enc), "parts": meta.parts,
                     "thumb": 0, "local": meta.local, "hash": meta.hash, "mtime": meta.mtime, "msgs": ""}
                groups[meta.grp] = f
            if meta.part == 1:
                f.update(name=meta.name, folder=meta.folder, star=int(meta.star))
                if (m.photo or (m.document and getattr(m.document, "thumbs", None))) and not meta.enc:
                    f["thumb"] = 1
            parts.setdefault(meta.grp, {})[meta.part] = m.id
        out = []
        for g, f in groups.items():
            pm = parts.get(g, {})
            if len(pm) < f["parts"]:
                continue          # unfinished upload
            f["msgs"] = ",".join(str(pm[k]) for k in sorted(pm))
            out.append(f)
        self.db.replace_all(out)
        Prefs.put("lastSync", int(time.time() * 1000))
        return len(out)

    # ------------------------------------------------------------ transfers
    def add(self, job):
        self.jobs.append(job)
        self.loop.call_soon_threadsafe(self._wake.set)
        self.bridge.jobs_changed()

    async def _worker(self):
        while True:
            job = next((j for j in self.jobs if j.status == "wait"), None)
            if job is None:
                self._wake.clear()
                await self._wake.wait()
                continue
            job.status = "run"; self.bridge.jobs_changed()
            try:
                if job.kind == "up":
                    await self._upload(job)
                else:
                    await self._download(job)
                job.status = "done"; job.progress = 1
            except Exception as e:
                traceback.print_exc()
                job.status = "fail"; job.err = self.explain(e)
            self.bridge.jobs_changed()
            self.bridge.cloud_changed()

    def _prog(self, job, base, span, label):
        last = [0]

        def cb(done, total):
            now = time.time()
            if total and now - last[0] > 0.25:
                last[0] = now
                job.progress = base + span * done / total; job.label = label
                self.bridge.jobs_changed()
        return cb

    async def _upload(self, job):
        ch = await self.channel()
        src = job.path
        sz = os.path.getsize(src)
        if sz == 0:
            raise Exception(t("ফাঁকা ফাইল", "Empty file"))
        name = job.name or os.path.basename(src)
        h = quick_hash(src)
        if job.auto and h and self.db.files("hash=? AND size=?", (h, sz)):
            st = os.stat(src); self.db.mark_backed(src, sz, int(st.st_mtime * 1000), "")
            return
        pw = Prefs.get("encPass", "")
        enc = bool(Prefs.get("encrypt", False) and pw)
        m = Meta(); m.grp = Meta.new_grp(); m.name = name
        m.folder = job.folder or "/"
        if m.folder == "/" and Prefs.get("autoSort", True):
            m.folder = type_folder(name)
        m.size = sz; m.mime = mime(name); m.enc = enc; m.mtime = int(os.path.getmtime(src) * 1000); m.local = src; m.hash = h
        temps = []
        try:
            work = src
            if enc:
                job.label = t("এনক্রিপ্ট হচ্ছে…", "Encrypting…"); self.bridge.jobs_changed()
                work = os.path.join(CACHE_DIR, m.grp + ".mge"); temps.append(work)
                await asyncio.to_thread(encrypt_file, src, work, pw, self._prog(job, 0, 0.15, job.label))
            pieces = [work]
            wl = os.path.getsize(work)
            if wl > PART_SIZE:
                pieces = []
                count = (wl + PART_SIZE - 1) // PART_SIZE
                with open(work, "rb") as fi:
                    for i in range(count):
                        p = os.path.join(CACHE_DIR, f"{m.grp}.part{i + 1}"); temps.append(p)
                        await asyncio.to_thread(_copy_part, fi, p, min(PART_SIZE, wl - i * PART_SIZE))
                        pieces.append(p)
                m.parts = count
            thumb = None
            if not enc and m.mime.startswith("image"):
                thumb = await asyncio.to_thread(make_thumb, src, m.grp)
                if thumb:
                    temps.append(thumb)
            ids = []
            try:
                for i, p in enumerate(pieces):
                    m.part = i + 1
                    label = (t("আপলোড ", "Upload ") + f"{i + 1}/{len(pieces)}") if len(pieces) > 1 else t("আপলোড হচ্ছে…", "Uploading…")
                    base = 0.15 if enc or len(pieces) > 1 else 0
                    span = (1 - base) / len(pieces)
                    attrs = None
                    from telethon.tl.types import DocumentAttributeFilename
                    attrs = [DocumentAttributeFilename(name if len(pieces) == 1 and not enc else f"{m.grp}.part{i + 1}" if len(pieces) > 1 else name + ".mge")]
                    msg = await self.client.send_file(ch, p, caption=m.caption(), parse_mode=None, force_document=True,
                                                      thumb=thumb if i == 0 else None, attributes=attrs,
                                                      progress_callback=self._prog(job, base + span * i, span, label))
                    ids.append(msg.id)
            except Exception:
                if ids:
                    await self.client.delete_messages(ch, ids)
                raise
            f = {"grp": m.grp, "name": m.name, "folder": m.folder, "size": sz, "mime": m.mime, "date": int(time.time() * 1000),
                 "star": 0, "enc": int(enc), "parts": m.parts, "thumb": int(bool(thumb)), "local": src, "hash": h, "mtime": m.mtime,
                 "msgs": ",".join(map(str, ids))}
            self.db.put(f)
            self.db.mark_backed(src, sz, m.mtime, m.grp)
        finally:
            for p in temps:
                try:
                    os.remove(p)
                except OSError:
                    pass

    async def fetch(self, f, dest, prog=None):
        """Download (join, decrypt) a cloud file to dest."""
        ch = await self.channel()
        ids = [int(x) for x in (f.get("msgs") or "").split(",") if x]
        if not ids:
            raise Exception(t("ফাইলের তথ্য নেই", "No file info"))
        msgs = await self.client.get_messages(ch, ids=ids)
        tmp = []
        try:
            for i, m in enumerate(msgs):
                if m is None or not m.media:
                    raise Exception(t("ক্লাউডে ফাইলটি নেই (মুছে গেছে?)", "File not in the cloud (deleted?)"))
                p = os.path.join(CACHE_DIR, f"{f['grp']}.dl{i}")
                cb = prog(i, len(msgs)) if prog else None
                await self.client.download_media(m, file=p, progress_callback=cb)
                tmp.append(p)
            os.makedirs(os.path.dirname(dest) or ".", exist_ok=True)
            joined = tmp[0]
            if len(tmp) > 1:
                joined = os.path.join(CACHE_DIR, f["grp"] + ".join")
                await asyncio.to_thread(_join, tmp, joined); tmp.append(joined)
            if f.get("enc") or is_encrypted(joined):
                pw = Prefs.get("encPass", "")
                if not pw:
                    raise Exception(t("এই ফাইল এনক্রিপ্টেড। সেটিংসে পাসওয়ার্ড দিন।", "This file is encrypted. Set the password in Settings."))
                await asyncio.to_thread(decrypt_file, joined, dest, pw)
            else:
                await asyncio.to_thread(shutil.copyfile, joined, dest)
            return dest
        finally:
            for p in tmp:
                try:
                    os.remove(p)
                except OSError:
                    pass

    async def _download(self, job):
        def prog(i, n):
            return self._prog(job, i / n, 1 / n, t("ডাউনলোড হচ্ছে…", "Downloading…"))
        await self.fetch(job.f, job.dest, prog)
        job.label = job.dest

    # ------------------------------------------------------------ edit / delete
    async def save_meta(self, f):
        if f["grp"].startswith("tg"):
            self.db.put(f); return
        ch = await self.channel()
        ids = [int(x) for x in (f.get("msgs") or "").split(",") if x]
        for i, mid in enumerate(ids):
            await self.client.edit_message(ch, mid, Meta.of(f, i + 1).caption(), parse_mode=None)
        self.db.put(f)

    async def trash(self, fs):
        for f in fs:
            if not f["folder"].startswith("/.trash"):
                f["folder"] = "/.trash" + f["folder"]; f["date"] = int(time.time() * 1000)
                await self.save_meta(f)

    async def restore(self, fs):
        for f in fs:
            if f["folder"].startswith("/.trash"):
                f["folder"] = f["folder"][7:] or "/"
                await self.save_meta(f)

    async def purge(self, fs):
        ch = await self.channel()
        ids = [int(x) for f in fs for x in (f.get("msgs") or "").split(",") if x]
        for i in range(0, len(ids), 90):
            await self.client.delete_messages(ch, ids[i:i + 90])
        for f in fs:
            self.db.delete(f["grp"])

    async def thumb(self, f):
        p = os.path.join(CACHE_DIR, "thumbs", f["grp"] + ".jpg")
        if os.path.exists(p):
            return p
        os.makedirs(os.path.dirname(p), exist_ok=True)
        ch = await self.channel()
        mid = int((f.get("msgs") or "0").split(",")[0] or 0)
        m = await self.client.get_messages(ch, ids=mid)
        if not m:
            return None
        r = await self.client.download_media(m, file=p, thumb=-1)
        return r


def _copy_part(fi, path, n):
    with open(path, "wb") as o:
        while n > 0:
            b = fi.read(min(1 << 20, n))
            if not b:
                break
            o.write(b); n -= len(b)


def _join(parts, out):
    with open(out, "wb") as o:
        for p in parts:
            with open(p, "rb") as i:
                shutil.copyfileobj(i, o, 1 << 20)


def make_thumb(src, grp):
    try:
        from PyQt5.QtGui import QImage
        from PyQt5.QtCore import Qt
        img = QImage(src)
        if img.isNull():
            return None
        img = img.scaled(320, 320, Qt.KeepAspectRatio, Qt.SmoothTransformation)
        p = os.path.join(CACHE_DIR, grp + "_t.jpg")
        img.save(p, "JPG", 80)
        return p
    except Exception:
        return None
