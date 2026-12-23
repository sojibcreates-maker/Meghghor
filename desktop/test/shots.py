"""Headless UI check: renders every screen with sample data (no Telegram) to PNG files."""
import os, sys, tempfile, time, json
home = tempfile.mkdtemp(); os.environ["HOME"] = home; os.environ["QT_QPA_PLATFORM"] = "offscreen"
os.makedirs(home + "/.config/meghghor", exist_ok=True)
lang, theme = sys.argv[1], sys.argv[2]
json.dump({"lang": lang, "theme": theme, "lastSync": 1, "dirs": [home + "/Pictures"]}, open(home + "/.config/meghghor/settings.json", "w"))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "src")); sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "src", "lib"))
from PyQt5.QtWidgets import QApplication
from PyQt5.QtCore import QTimer
from meghghor import app as A
from meghghor.cloud import Cloud, Job
OUT = os.path.join(os.path.dirname(__file__), "shots"); os.makedirs(OUT, exist_ok=True)

class Me: first_name = "Sojib"; phone = "97471411438"

class Fake(Cloud):
    async def connect(self):
        self.me = Me(); return sys.argv[3] if len(sys.argv) > 3 else "ready"

qa = QApplication([]); A.load_fonts(); qa.setFont(A.QFont("Hind Siliguri", 11)); qa.setStyleSheet(A.qss())
br = A.Bridge(); cl = Fake(br)
now = int(time.time() * 1000)
names = [("Passport scan.pdf", "/ডকুমেন্ট", "application/pdf", 2_400_000), ("Doha trip.mp4", "/ভিডিও", "video/mp4", 182_000_000),
         ("IMG_2041.jpg", "/ছবি", "image/jpeg", 3_100_000), ("IMG_2042.jpg", "/ছবি", "image/jpeg", 2_900_000), ("CV Sojib.docx", "/ডকুমেন্ট", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 88_000),
         ("Nasheed.mp3", "/অডিও", "audio/mpeg", 6_200_000), ("backup.zip", "/আর্কাইভ", "application/zip", 540_000_000), ("Meghghor-v2.2.apk", "/অ্যাপ", "application/vnd.android.package-archive", 17_900_000),
         ("notes.txt", "/", "text/plain", 1200), ("Visa.pdf", "/.trash/ডকুমেন্ট", "application/pdf", 400_000)]
for i, (n, f, m, s) in enumerate(names):
    cl.db.put({"grp": f"g{i}", "name": n, "folder": f, "size": s, "mime": m, "date": now - i * 86400000, "star": int(i in (0, 2)), "enc": int(i == 4), "parts": 1, "thumb": 0, "local": "", "hash": "", "mtime": 0, "msgs": str(100 + i)})
w = A.Main(cl); w.resize(1280, 800); w.show()
j1 = Job("up", "IMG_2050.jpg", "/x", "/"); j1.status = "run"; j1.progress = 0.42; j1.label = "আপলোড হচ্ছে…" if lang == "bn" else "Uploading…"
j2 = Job("down", "Passport scan.pdf"); j2.status = "done"; j2.label = "~/Downloads/Meghghor/Passport scan.pdf"
cl.jobs = [j2, j1]
tag = f"{lang}-{theme}"
def snap(name): qa.processEvents(); w.grab().save(f"{OUT}/{tag}-{name}.png")
def run():
    if len(sys.argv) > 3:
        snap(sys.argv[3]); qa.quit(); return
    for i, nm in enumerate(["home", "cloud", "photos", "bin", "transfers", "settings", "dev"]):
        w.nav_to(i); snap(nm)
    w.nav_to(1); w.cloud_page.go("/ছবি"); snap("folder")
    w.cloud_page.set_filter("star"); snap("starred")
    # built-in viewer on sample files
    from meghghor.app import open_local_viewer
    from PyQt5.QtGui import QImage, QColor as QC
    sd = os.path.join(home, "samples"); os.makedirs(sd, exist_ok=True)
    img = QImage(1600, 1000, QImage.Format_RGB32); img.fill(QC("#7FB3F5")); img.save(sd + "/photo.jpg")
    open(sd + "/notes.py", "w").write("def hello(name):\n    # মেঘঘর\n    return f'Hello {name}'\n" * 20)
    open(sd + "/table.csv", "w").write("Name,City,Amount\nSojib,Doha,1200\nRahim,Dhaka,800\nKarim,Sylhet,450\n")
    open(sd + "/readme.md", "w").write("# মেঘঘর\n\n**Unlimited** cloud in your own *Telegram*.\n\n- Fast\n- Private\n- Open source\n")
    import zipfile
    with zipfile.ZipFile(sd + "/pack.zip", "w") as z:
        z.writestr("docs/a.txt", "a" * 1000); z.writestr("img/b.png", "b" * 5000)
    with zipfile.ZipFile(sd + "/letter.docx", "w") as z:
        z.writestr("word/document.xml", '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Application letter</w:t></w:r></w:p><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>Dear Sir, </w:t></w:r><w:r><w:t>I am writing to apply for the post.</w:t></w:r></w:p></w:body></w:document>')
    open(sd + "/data.bin", "wb").write(bytes(range(256)) * 10)
    import subprocess
    try:
        from PyQt5.QtGui import QPdfWriter, QPainter as QP, QPageSize
        pw = QPdfWriter(sd + "/doc.pdf"); pw.setPageSize(QPageSize(QPageSize.A4)); pp = QP(pw); f = pp.font(); f.setPointSize(28); pp.setFont(f)
        pp.drawText(400, 800, "Page one — Meghghor PDF"); pw.newPage(); pp.drawText(400, 800, "Page two"); pp.end()
    except Exception as e:
        print("pdf", e)
    for n in ("photo.jpg", "notes.py", "table.csv", "readme.md", "pack.zip", "letter.docx", "doc.pdf", "data.bin"):
        v = open_local_viewer(w, os.path.join(sd, n)); v.resize(1100, 720); qa.processEvents(); QTimer.singleShot(0, lambda: None); qa.processEvents()
        v.grab().save(f"{OUT}/{tag}-view-{n.split('.')[0]}.png"); v.close()
    w.show_keys(); snap("keys"); w.show_phone(); snap("phone"); w.show_code("SentCodeTypeApp"); snap("code")
    qa.quit()
QTimer.singleShot(800, run); qa.exec_()
print("ok")
