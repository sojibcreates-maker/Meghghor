"""Self-update from GitHub Releases.

The app asks GitHub for the newest release of the repo, compares its tag (v1.2) with
its own VERSION, and, when newer, downloads the .deb asset and installs it with
pkexec (the system password prompt). Falls back to opening the .deb in the
system's package installer (Deepin Package Installer, GNOME Software…).
"""
import json, os, re, shutil, subprocess, time, urllib.request
from .core import VERSION, CACHE_DIR, Prefs

OWNER = "sojibcreates-maker"
REPO = "Meghghor"
API = f"https://api.github.com/repos/{OWNER}/{REPO}/releases"
PAGE = f"https://github.com/{OWNER}/{REPO}/releases"
UA = {"User-Agent": f"Meghghor-Desktop/{VERSION}", "Accept": "application/vnd.github+json"}


def vtuple(v):
    """'v1.10' -> (1, 10); ignores anything that is not a number."""
    return tuple(int(x) for x in re.findall(r"\d+", v or "")[:4]) or (0,)


def newer(remote, local=VERSION):
    return vtuple(remote) > vtuple(local)


class Release:
    def __init__(self, j):
        self.tag = j.get("tag_name", "")
        self.name = j.get("name") or self.tag
        self.notes = (j.get("body") or "").strip()
        self.url = j.get("html_url", PAGE)
        self.date = j.get("published_at", "")[:10]
        self.deb = None; self.size = 0
        for a in j.get("assets", []):
            if a.get("name", "").endswith(".deb"):
                self.deb = a["browser_download_url"]; self.size = a.get("size", 0); self.deb_name = a["name"]
                break

    @property
    def version(self):
        return ".".join(map(str, vtuple(self.tag)))


def latest(timeout=15):
    """Newest desktop release (one that carries a .deb). Raises on network errors."""
    req = urllib.request.Request(API + "?per_page=10", headers=UA)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        data = json.loads(r.read().decode("utf-8"))
    Prefs.put("updChecked", int(time.time()))
    for j in data:
        if j.get("draft") or j.get("prerelease"):
            continue
        rel = Release(j)
        if rel.deb:
            return rel
    return None


def due():
    """Check at most once a day on start, unless the user turned it off."""
    return Prefs.get("autoUpdate", True) and time.time() - Prefs.get("updChecked", 0) > 20 * 3600


def download(rel, prog=None):
    d = os.path.join(CACHE_DIR, "update"); os.makedirs(d, exist_ok=True)
    out = os.path.join(d, rel.deb_name); tmp = out + ".part"
    req = urllib.request.Request(rel.deb, headers={"User-Agent": UA["User-Agent"]})
    with urllib.request.urlopen(req, timeout=60) as r, open(tmp, "wb") as f:
        total = int(r.headers.get("Content-Length") or rel.size or 0); done = 0
        while True:
            b = r.read(1 << 16)
            if not b:
                break
            f.write(b); done += len(b)
            if prog:
                prog(done, total)
    if total and os.path.getsize(tmp) != total:
        raise IOError("download incomplete")
    os.replace(tmp, out)
    return out


def install(deb):
    """Returns 'installed', 'opened' (handed to the package installer) or raises."""
    if shutil.which("pkexec") and shutil.which("apt-get"):
        r = subprocess.run(["pkexec", "apt-get", "install", "-y", "--allow-downgrades", deb], capture_output=True, text=True)
        if r.returncode == 0:
            return "installed"
        if r.returncode in (126, 127):     # user closed the password box / not authorised
            raise PermissionError("cancelled")
    for tool in ("deepin-deb-installer", "gdebi-gtk", "xdg-open"):
        if shutil.which(tool):
            subprocess.Popen([tool, deb], start_new_session=True)
            return "opened"
    raise RuntimeError("no installer found")


def restart():
    exe = shutil.which("meghghor") or "/usr/bin/meghghor"
    subprocess.Popen([exe], start_new_session=True)
