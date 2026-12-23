"""Local index of the cloud (rebuilt from the Telegram channel by sync)."""
import os, sqlite3, threading
from .core import CONFIG_DIR

COLS = ["grp", "name", "folder", "size", "mime", "date", "star", "enc", "parts", "thumb", "local", "hash", "mtime", "msgs"]


class Db:
    _lock = threading.RLock()

    def __init__(self, path=os.path.join(CONFIG_DIR, "index.db")):
        self.c = sqlite3.connect(path, check_same_thread=False)
        self.c.row_factory = sqlite3.Row
        with self._lock:
            self.c.executescript("""
            CREATE TABLE IF NOT EXISTS files(grp TEXT PRIMARY KEY, name TEXT, folder TEXT, size INTEGER, mime TEXT, date INTEGER,
              star INTEGER DEFAULT 0, enc INTEGER DEFAULT 0, parts INTEGER DEFAULT 1, thumb INTEGER DEFAULT 0, local TEXT, hash TEXT,
              mtime INTEGER DEFAULT 0, msgs TEXT);
            CREATE TABLE IF NOT EXISTS folders(path TEXT PRIMARY KEY, color INTEGER DEFAULT 0);
            CREATE TABLE IF NOT EXISTS backed(path TEXT PRIMARY KEY, size INTEGER, mtime INTEGER, grp TEXT);
            CREATE INDEX IF NOT EXISTS ix_folder ON files(folder);
            """)

    def q(self, sql, args=()):
        with self._lock:
            return [dict(r) for r in self.c.execute(sql, args).fetchall()]

    def x(self, sql, args=()):
        with self._lock:
            self.c.execute(sql, args); self.c.commit()

    def files(self, where="1", args=(), order="date DESC"):
        return self.q(f"SELECT * FROM files WHERE {where} ORDER BY {order}", args)

    def put(self, f):
        with self._lock:
            self.c.execute(f"INSERT OR REPLACE INTO files({','.join(COLS)}) VALUES({','.join('?' * len(COLS))})",
                           [f.get(k) for k in COLS])
            self.c.commit()

    def replace_all(self, files):
        with self._lock:
            self.c.execute("DELETE FROM files")
            for f in files:
                self.c.execute(f"INSERT OR REPLACE INTO files({','.join(COLS)}) VALUES({','.join('?' * len(COLS))})", [f.get(k) for k in COLS])
            self.c.commit()

    def delete(self, grp):
        self.x("DELETE FROM files WHERE grp=?", (grp,))

    def stats(self):
        r = self.q("SELECT COUNT(*) n, COALESCE(SUM(size),0) s FROM files WHERE folder NOT LIKE '/.trash%'")[0]
        return r["n"], r["s"]

    def subfolders(self, path):
        """Folders directly inside path: from saved folders and from the files' own folder paths."""
        pre = "/" if path == "/" else path + "/"
        out = set()
        for r in self.q("SELECT DISTINCT folder p FROM files UNION SELECT path p FROM folders"):
            p = r["p"] or "/"
            if p.startswith("/.trash") or not p.startswith(pre) or p == path:
                continue
            rest = p[len(pre):]
            if rest:
                out.add(pre + rest.split("/")[0])
        return sorted(out, key=lambda s: s.lower())

    def folder_count(self, path):
        return self.q("SELECT COUNT(*) n FROM files WHERE folder=? OR folder LIKE ?", (path, path + "/%"))[0]["n"]

    def add_folder(self, path, color=0):
        self.x("INSERT OR IGNORE INTO folders(path,color) VALUES(?,?)", (path, color))

    def folder_color(self, path):
        r = self.q("SELECT color FROM folders WHERE path=?", (path,))
        return r[0]["color"] if r else 0

    def set_folder_color(self, path, c):
        self.x("INSERT OR REPLACE INTO folders(path,color) VALUES(?,?)", (path, c))

    def backed(self, path, size, mtime):
        r = self.q("SELECT 1 FROM backed WHERE path=? AND size=? AND mtime=?", (path, size, mtime))
        return bool(r)

    def mark_backed(self, path, size, mtime, grp):
        self.x("INSERT OR REPLACE INTO backed VALUES(?,?,?,?)", (path, size, mtime, grp))
