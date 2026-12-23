"""Built-in file viewer: opens nearly every kind of file inside মেঘঘর.

Images (zoom, GIF animation), video and audio (player), PDF (pages via poppler),
text and code, Markdown, HTML, CSV/TSV tables, Word/OpenDocument text, Excel
sheets, ZIP/TAR/APK contents, and an info card with "open in another app" for
anything else.
"""
import csv, html, io, os, shutil, subprocess, tarfile, tempfile, zipfile, re
import xml.etree.ElementTree as ET
from PyQt5.QtCore import Qt, QSize, QUrl, QTimer, pyqtSignal
from PyQt5.QtGui import QPixmap, QMovie, QFont, QImageReader, QDesktopServices, QKeySequence, QColor, QPalette
from PyQt5.QtWidgets import (QDialog, QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton, QScrollArea, QPlainTextEdit,
                             QTextBrowser, QTableWidget, QTableWidgetItem, QHeaderView, QSlider, QStackedWidget, QShortcut,
                             QSizePolicy, QFrame, QProgressBar, QAbstractItemView)
from . import icons
from .core import t, num, size, kind, mime

TEXT_EXT = set("""txt log md markdown rst ini cfg conf toml yaml yml json xml csv tsv srt vtt sub py pyw java kt kts c h cc cpp hpp cs go rs
js mjs cjs ts tsx jsx css scss sass less html htm php rb pl lua sh bash zsh fish bat cmd ps1 sql gradle properties dart swift r m
tex bib desktop service env gitignore dockerfile makefile cmake nfo lrc""".split())
IMG_EXT = {"png", "jpg", "jpeg", "gif", "bmp", "webp", "svg", "ico", "tif", "tiff", "ppm", "pgm", "xpm", "heic", "avif", "jfif"}
AV_EXT = {"mp4", "mkv", "webm", "avi", "mov", "m4v", "3gp", "flv", "wmv", "ts", "mpg", "mpeg",
          "mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac", "wma", "amr"}
ARCH_EXT = {"zip", "apk", "jar", "xapk", "aab", "epub", "tar", "gz", "tgz", "bz2", "tbz2", "xz", "txz"}
MAX_TEXT = 4 * 1024 * 1024


def ext(name):
    n = name.lower()
    if "." not in n:
        return n          # Makefile, Dockerfile…
    return n.rsplit(".", 1)[1]


def what(path, name=None):
    """Decide which viewer a file gets."""
    name = name or os.path.basename(path)
    e, m = ext(name), mime(name)
    if e in IMG_EXT or m.startswith("image/"):
        return "image"
    if e in AV_EXT or m.startswith(("video/", "audio/")):
        return "media"
    if e == "pdf":
        return "pdf"
    if e in ("md", "markdown"):
        return "markdown"
    if e in ("html", "htm"):
        return "html"
    if e in ("csv", "tsv"):
        return "table"
    if e in ("docx", "odt", "rtf", "doc"):
        return "document"
    if e in ("xlsx", "ods"):
        return "sheet"
    if e in ("pptx", "odp"):
        return "slides"
    if e in ARCH_EXT or name.lower().endswith((".tar.gz", ".tar.xz", ".tar.bz2")):
        return "archive"
    if e in TEXT_EXT or m.startswith("text/") or m in ("application/json", "application/xml", "application/javascript"):
        return "text"
    if _looks_text(path):
        return "text"
    return "other"


def _looks_text(path):
    try:
        with open(path, "rb") as f:
            b = f.read(4096)
        if b"\x00" in b:
            return False
        b.decode("utf-8")
        return True
    except Exception:
        return False


def read_text(path):
    with open(path, "rb") as f:
        b = f.read(MAX_TEXT)
    for enc in ("utf-8-sig", "utf-16", "cp1252", "latin-1"):
        try:
            s = b.decode(enc)
            if enc == "utf-16" and not b.startswith((b"\xff\xfe", b"\xfe\xff")):
                continue
            return s
        except Exception:
            pass
    return b.decode("utf-8", "replace")


# ---------------------------------------------------------------- office text extraction
W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"


def docx_html(path):
    with zipfile.ZipFile(path) as z:
        root = ET.fromstring(z.read("word/document.xml"))
    out = []
    for p in root.iter(W + "p"):
        style = p.find(f"{W}pPr/{W}pStyle")
        st = style.get(W + "val", "") if style is not None else ""
        runs = []
        for r in p.iter(W + "r"):
            txt = "".join((x.text or "") if x.tag == W + "t" else "\t" if x.tag == W + "tab" else "\n" if x.tag in (W + "br", W + "cr") else ""
                          for x in r)
            if not txt:
                continue
            rpr = r.find(W + "rPr")
            txt = html.escape(txt).replace("\n", "<br>")
            if rpr is not None and rpr.find(W + "b") is not None:
                txt = f"<b>{txt}</b>"
            if rpr is not None and rpr.find(W + "i") is not None:
                txt = f"<i>{txt}</i>"
            runs.append(txt)
        body = "".join(runs)
        if st.lower().startswith("heading") or st.lower() == "title":
            lvl = re.findall(r"\d", st)
            out.append(f"<h{min(3, int(lvl[0])) if lvl else 1}>{body}</h{min(3, int(lvl[0])) if lvl else 1}>")
        elif p.find(f"{W}pPr/{W}numPr") is not None:
            out.append(f"<p>• {body}</p>")
        else:
            out.append(f"<p>{body or '&nbsp;'}</p>")
    return "\n".join(out)


def odf_html(path):
    with zipfile.ZipFile(path) as z:
        root = ET.fromstring(z.read("content.xml"))
    out = []
    for el in root.iter():
        tag = el.tag.split("}")[-1]
        if tag in ("p", "h"):
            txt = html.escape("".join(el.itertext()))
            out.append(f"<h2>{txt}</h2>" if tag == "h" else f"<p>{txt or '&nbsp;'}</p>")
    return "\n".join(out)


def xlsx_rows(path, limit=3000):
    """First sheet of an .xlsx as rows of strings."""
    ns = "{http://schemas.openxmlformats.org/spreadsheetml/2006/main}"
    with zipfile.ZipFile(path) as z:
        shared = []
        if "xl/sharedStrings.xml" in z.namelist():
            for si in ET.fromstring(z.read("xl/sharedStrings.xml")).iter(ns + "si"):
                shared.append("".join(x.text or "" for x in si.iter(ns + "t")))
        sheets = sorted(n for n in z.namelist() if n.startswith("xl/worksheets/sheet"))
        root = ET.fromstring(z.read(sheets[0]))
    rows = []
    for r in root.iter(ns + "row"):
        cells = {}
        for c in r.iter(ns + "c"):
            ref = c.get("r", ""); col = 0
            for ch in re.match(r"[A-Z]*", ref).group():
                col = col * 26 + ord(ch) - 64
            v = c.find(ns + "v"); txt = v.text if v is not None else ""
            if c.get("t") == "s" and txt:
                txt = shared[int(txt)]
            elif c.get("t") == "inlineStr":
                txt = "".join(x.text or "" for x in c.iter(ns + "t"))
            cells[max(col, 1) - 1] = txt or ""
        if cells:
            rows.append([cells.get(i, "") for i in range(max(cells) + 1)])
        if len(rows) >= limit:
            break
    return rows


def pptx_html(path):
    A = "{http://schemas.openxmlformats.org/drawingml/2006/main}"
    with zipfile.ZipFile(path) as z:
        names = sorted((n for n in z.namelist() if re.match(r"ppt/slides/slide\d+\.xml$", n)), key=lambda n: int(re.findall(r"\d+", n)[0]))
        out = []
        for i, n in enumerate(names, 1):
            root = ET.fromstring(z.read(n))
            paras = ["".join(x.text or "" for x in p.iter(A + "t")) for p in root.iter(A + "p")]
            paras = [html.escape(p) for p in paras if p.strip()]
            if paras:
                out.append(f"<h3>{t('স্লাইড', 'Slide')} {num(i)}</h3><p><b>{paras[0]}</b></p>" + "".join(f"<p>{p}</p>" for p in paras[1:]))
    return "<hr>".join(out)


def archive_list(path, name):
    items = []
    low = name.lower()
    if zipfile.is_zipfile(path):
        with zipfile.ZipFile(path) as z:
            for i in z.infolist()[:5000]:
                items.append((i.filename, i.file_size, i.is_dir()))
    elif tarfile.is_tarfile(path):
        with tarfile.open(path) as tf:
            for i, m in enumerate(tf):
                if i >= 5000:
                    break
                items.append((m.name, m.size, m.isdir()))
    else:
        raise ValueError(t("এই আর্কাইভ পড়া যায়নি", "Can't read this archive"))
    return items


# ---------------------------------------------------------------- widgets
class ImageView(QScrollArea):
    def __init__(self, path):
        super().__init__()
        self.setAlignment(Qt.AlignCenter); self.setWidgetResizable(False); self.setFrameShape(QFrame.NoFrame)
        self.lbl = QLabel(); self.lbl.setAlignment(Qt.AlignCenter); self.setWidget(self.lbl)
        self.movie = None; self.zoom = 0  # 0 = fit
        rd = QImageReader(path); rd.setAutoTransform(True)
        if rd.supportsAnimation() and rd.imageCount() > 1:
            self.movie = QMovie(path); self.lbl.setMovie(self.movie); self.movie.start()
            self.src = None; self.lbl.adjustSize(); return
        img = rd.read()
        if img.isNull():
            raise ValueError(t("ছবিটি খোলা যায়নি", "Can't open this picture"))
        self.src = QPixmap.fromImage(img)
        QTimer.singleShot(0, self.apply)

    def info(self):
        return f"{self.src.width()} × {self.src.height()}" if self.src else ""

    def apply(self):
        if not self.src:
            return
        if self.zoom == 0:
            vs = self.viewport().size() - QSize(8, 8)
            s = min(1.0, vs.width() / self.src.width(), vs.height() / self.src.height())
        else:
            s = self.zoom
        self.cur = s
        self.lbl.setPixmap(self.src.scaled(max(1, int(self.src.width() * s)), max(1, int(self.src.height() * s)), Qt.KeepAspectRatio, Qt.SmoothTransformation))
        self.lbl.adjustSize()

    def zoom_by(self, f):
        if self.src:
            self.zoom = max(0.05, min(8, getattr(self, "cur", 1) * f)); self.apply()

    def fit(self):
        self.zoom = 0; self.apply()

    def resizeEvent(self, e):
        super().resizeEvent(e)
        if self.zoom == 0:
            self.apply()

    def wheelEvent(self, e):
        if e.modifiers() & Qt.ControlModifier:
            self.zoom_by(1.15 if e.angleDelta().y() > 0 else 1 / 1.15)
        else:
            super().wheelEvent(e)


def fmt_ms(ms):
    s = max(0, ms // 1000)
    h, m, s = s // 3600, s % 3600 // 60, s % 60
    return (f"{h}:{m:02d}:{s:02d}" if h else f"{m}:{s:02d}")


class MediaView(QWidget):
    def __init__(self, path, audio, C):
        super().__init__()
        from PyQt5.QtMultimedia import QMediaPlayer, QMediaContent
        from PyQt5.QtMultimediaWidgets import QVideoWidget
        v = QVBoxLayout(self); v.setContentsMargins(0, 0, 0, 0); v.setSpacing(10)
        self.player = QMediaPlayer(self)
        if audio:
            art = QLabel(); art.setAlignment(Qt.AlignCenter); art.setPixmap(icons.tile("music", icons.KIND_COLOR["music"], C["card2"], 220))
            v.addStretch(1); v.addWidget(art); v.addStretch(1)
        else:
            self.video = QVideoWidget(); self.video.setStyleSheet("background: black;"); self.video.setSizePolicy(QSizePolicy.Expanding, QSizePolicy.Expanding)
            pal = self.video.palette(); pal.setColor(QPalette.Window, QColor("black")); self.video.setPalette(pal); self.video.setAutoFillBackground(True)
            v.addWidget(self.video, 1); self.player.setVideoOutput(self.video)
        bar = QHBoxLayout(); bar.setSpacing(10)
        self.play = QPushButton(); self.play.setObjectName("round"); self.play.setCursor(Qt.PointingHandCursor)
        self.play.clicked.connect(self.toggle); self.on = C["on"]
        self.pos = QSlider(Qt.Horizontal); self.pos.sliderMoved.connect(self.player.setPosition)
        self.time = QLabel("0:00 / 0:00"); self.time.setObjectName("sub")
        self.vol = QSlider(Qt.Horizontal); self.vol.setRange(0, 100); self.vol.setValue(80); self.vol.setFixedWidth(100)
        self.vol.valueChanged.connect(self.player.setVolume); self.player.setVolume(80)
        bar.addWidget(self.play); bar.addWidget(self.pos, 1); bar.addWidget(self.time); bar.addSpacing(6)
        vl = QLabel("🔊"); bar.addWidget(vl); bar.addWidget(self.vol)
        v.addLayout(bar)
        self.player.durationChanged.connect(lambda d: (self.pos.setRange(0, d), self.tick()))
        self.player.positionChanged.connect(lambda p: (None if self.pos.isSliderDown() else self.pos.setValue(p), self.tick()))
        self.player.stateChanged.connect(lambda s: self.paint_btn())
        self.player.error.connect(self.failed)
        self.err = None
        self.player.setMedia(QMediaContent(QUrl.fromLocalFile(path)))
        self.player.play(); self.paint_btn()

    def failed(self, *_):
        self.err = self.player.errorString()
        self.time.setText("✕ " + t("এই ফরম্যাট চালানো যায়নি। “অন্য অ্যাপে খুলুন” চাপুন।", "Can't play this format. Use “Open in another app”."))

    def tick(self):
        if not self.err:
            self.time.setText(f"{fmt_ms(self.player.position())} / {fmt_ms(self.player.duration())}")

    def paint_btn(self):
        from PyQt5.QtMultimedia import QMediaPlayer
        playing = self.player.state() == QMediaPlayer.PlayingState
        self.play.setIcon(icons.icon("pause" if playing else "play", self.on)); self.play.setIconSize(QSize(22, 22))

    def toggle(self):
        from PyQt5.QtMultimedia import QMediaPlayer
        self.player.pause() if self.player.state() == QMediaPlayer.PlayingState else self.player.play()

    def seek(self, ms):
        self.player.setPosition(max(0, self.player.position() + ms))

    def stop(self):
        self.player.stop()


class PdfView(QWidget):
    """Renders one page at a time with pdftoppm (poppler-utils), cached."""

    def __init__(self, path):
        super().__init__()
        if not shutil.which("pdftoppm"):
            raise ValueError(t("PDF দেখাতে poppler-utils দরকার: sudo apt install poppler-utils", "PDF view needs poppler-utils: sudo apt install poppler-utils"))
        self.path = path; self.tmp = tempfile.mkdtemp(prefix="mg_pdf_"); self.page = 1; self.dpi = 110
        self.pages = 1
        try:
            out = subprocess.run(["pdfinfo", path], capture_output=True, text=True, timeout=20).stdout
            m = re.search(r"Pages:\s+(\d+)", out); self.pages = int(m.group(1)) if m else 1
        except Exception:
            pass
        v = QVBoxLayout(self); v.setContentsMargins(0, 0, 0, 0)
        self.view = QScrollArea(); self.view.setAlignment(Qt.AlignHCenter); self.view.setFrameShape(QFrame.NoFrame)
        self.lbl = QLabel(); self.view.setWidget(self.lbl); v.addWidget(self.view, 1)
        self.show_page()

    def info(self):
        return f"{t('পৃষ্ঠা', 'Page')} {num(self.page)}/{num(self.pages)}"

    def show_page(self):
        key = os.path.join(self.tmp, f"p{self.page}_{self.dpi}")
        png = key + ".png"
        if not os.path.exists(png):
            subprocess.run(["pdftoppm", "-png", "-r", str(self.dpi), "-f", str(self.page), "-l", str(self.page), "-singlefile", self.path, key],
                           capture_output=True, timeout=60)
        pm = QPixmap(png)
        if pm.isNull():
            raise ValueError(t("PDF খোলা যায়নি (পাসওয়ার্ড দেওয়া বা নষ্ট?)", "Can't open the PDF (password-protected or damaged?)"))
        self.lbl.setPixmap(pm); self.lbl.adjustSize(); self.view.verticalScrollBar().setValue(0)
        if hasattr(self, "changed"):
            self.changed()

    def go(self, d):
        p = min(self.pages, max(1, self.page + d))
        if p != self.page:
            self.page = p; self.show_page()

    def zoom_by(self, f):
        self.dpi = int(max(50, min(300, self.dpi * f))); self.show_page()

    def fit(self):
        self.dpi = 110; self.show_page()


def table_widget(rows, header=None):
    tw = QTableWidget(); cols = max((len(r) for r in rows), default=0)
    tw.setColumnCount(cols); tw.setRowCount(len(rows)); tw.setEditTriggers(QAbstractItemView.NoEditTriggers)
    tw.setAlternatingRowColors(True)
    if header:
        tw.setHorizontalHeaderLabels(header)
    for i, r in enumerate(rows):
        for j, c in enumerate(r):
            tw.setItem(i, j, QTableWidgetItem(str(c)))
    tw.horizontalHeader().setSectionResizeMode(QHeaderView.Interactive); tw.resizeColumnsToContents()
    for j in range(cols):
        if tw.columnWidth(j) > 320:
            tw.setColumnWidth(j, 320)
    return tw


# ---------------------------------------------------------------- the window
class Viewer(QDialog):
    """Opens a local file. `items` lets ← / → step through neighbours (each item: dict with name, and either path or a cloud file)."""
    def __init__(self, parent, path, name, C, items=None, index=0, fetch=None, on_download=None):
        super().__init__(parent)
        self.C = C; self.items = items or []; self.index = index; self.fetch = fetch; self.on_download = on_download
        self.setWindowTitle(name); self.resize(1100, 760); self.setMinimumSize(640, 460)
        self.setStyleSheet(f"QDialog {{ background: {C['bg']}; }} QPlainTextEdit, QTextBrowser, QTableWidget {{ background: {C['card']}; border: none; border-radius: 18px; padding: 14px; font-size: 14px; }}"
                           f" QTableWidget {{ gridline-color: {C['line']}; alternate-background-color: {C['card2']}; }} QHeaderView::section {{ background: {C['card2']}; border: none; padding: 6px; font-weight: 700; }}"
                           f" QSlider::groove:horizontal {{ height: 6px; background: {C['card2']}; border-radius: 3px; }} QSlider::sub-page:horizontal {{ background: {C['accent']}; border-radius: 3px; }}"
                           f" QSlider::handle:horizontal {{ background: {C['accent']}; width: 16px; height: 16px; margin: -5px 0; border-radius: 8px; }}")
        v = QVBoxLayout(self); v.setContentsMargins(18, 14, 18, 18); v.setSpacing(12)
        top = QHBoxLayout(); top.setSpacing(8)
        self.prev = self._btn("back", t("আগের ফাইল (←)", "Previous (←)"), lambda: self.step(-1))
        self.next = self._btn("next", t("পরের ফাইল (→)", "Next (→)"), lambda: self.step(1))
        tv = QVBoxLayout(); tv.setSpacing(0)
        self.title = QLabel(); self.title.setStyleSheet("font-size: 17px; font-weight: 700;")
        self.sub = QLabel(); self.sub.setObjectName("sub")
        tv.addWidget(self.title); tv.addWidget(self.sub)
        top.addWidget(self.prev); top.addWidget(self.next); top.addSpacing(6); top.addLayout(tv, 1)
        self.zout = self._btn("minus", t("ছোট করুন (Ctrl −)", "Zoom out (Ctrl −)"), lambda: self.zoom(1 / 1.25))
        self.zfit = self._btn("fit", t("মানানসই", "Fit"), lambda: self.zoom(0))
        self.zin = self._btn("plus", t("বড় করুন (Ctrl +)", "Zoom in (Ctrl +)"), lambda: self.zoom(1.25))
        self.pgup = self._btn("up", t("আগের পৃষ্ঠা", "Previous page"), lambda: self.page(-1))
        self.pgdn = self._btn("down", t("পরের পৃষ্ঠা", "Next page"), lambda: self.page(1))
        for b in (self.pgup, self.pgdn, self.zout, self.zfit, self.zin):
            top.addWidget(b)
        top.addSpacing(6)
        self.dl = self._btn("download", t("ডাউনলোড", "Download"), self.download)
        top.addWidget(self.dl)
        ext_btn = QPushButton("  " + t("অন্য অ্যাপে খুলুন", "Open in another app")); ext_btn.setObjectName("tonal"); ext_btn.setCursor(Qt.PointingHandCursor)
        ext_btn.setIcon(icons.icon("external", C["ink"])); ext_btn.clicked.connect(self.external); top.addWidget(ext_btn)
        top.addWidget(self._btn("close", t("বন্ধ (Esc)", "Close (Esc)"), self.close))
        v.addLayout(top)
        self.body = QStackedWidget(); v.addWidget(self.body, 1)
        self.loading = QWidget(); ll = QVBoxLayout(self.loading); ll.setAlignment(Qt.AlignCenter)
        self.load_lbl = QLabel(t("খোলা হচ্ছে…", "Opening…")); self.load_lbl.setObjectName("sub"); self.load_lbl.setAlignment(Qt.AlignCenter)
        self.load_bar = QProgressBar(); self.load_bar.setRange(0, 1000); self.load_bar.setFixedWidth(320); self.load_bar.setTextVisible(False)
        ll.addWidget(self.load_lbl); ll.addWidget(self.load_bar, 0, Qt.AlignHCenter)
        self.body.addWidget(self.loading)
        for k, f in ((Qt.Key_Left, lambda: self.step(-1)), (Qt.Key_Right, lambda: self.step(1)), (Qt.Key_Space, self.space),
                     (Qt.Key_PageDown, lambda: self.page(1)), (Qt.Key_PageUp, lambda: self.page(-1))):
            QShortcut(QKeySequence(k), self, f)
        QShortcut(QKeySequence.ZoomIn, self, lambda: self.zoom(1.25)); QShortcut(QKeySequence("Ctrl+="), self, lambda: self.zoom(1.25))
        QShortcut(QKeySequence.ZoomOut, self, lambda: self.zoom(1 / 1.25)); QShortcut(QKeySequence("Ctrl+0"), self, lambda: self.zoom(0))
        QShortcut(QKeySequence("F11"), self, lambda: self.showNormal() if self.isFullScreen() else self.showFullScreen())
        self.widget = None; self.path = None
        if path:
            self.show_file(path, name)
        else:
            self.set_loading(name); self._nav_buttons()
            QTimer.singleShot(0, lambda: self.fetch(self.items[self.index], self, self.index))

    def _btn(self, ic, tip, cb):
        b = QPushButton(); b.setObjectName("tonal"); b.setToolTip(tip); b.setCursor(Qt.PointingHandCursor)
        b.setIcon(icons.icon(ic, self.C["ink"])); b.setIconSize(QSize(20, 20)); b.setFixedSize(42, 42)
        b.setStyleSheet("padding: 0; border-radius: 21px;"); b.clicked.connect(cb)
        return b

    # ------------------------------------------------ navigation
    def step(self, d):
        if not self.items:
            return
        i = self.index + d
        if not 0 <= i < len(self.items):
            return
        self.index = i; it = self.items[i]
        self.path = None
        if it.get("path"):
            self.show_file(it["path"], it["name"])
        elif self.fetch:
            self.set_loading(it["name"]); self._nav_buttons()
            self.fetch(it, self, i)

    def set_loading(self, name, p=None, label=None):
        self._stop()
        self.title.setText(name); self.setWindowTitle(name); self.sub.setText("")
        self.load_lbl.setText(label or t("খোলা হচ্ছে…", "Opening…"))
        if p is None:
            self.load_bar.setRange(0, 0)
        else:
            self.load_bar.setRange(0, 1000); self.load_bar.setValue(int(p * 1000))
        self.body.setCurrentWidget(self.loading)

    def fetched(self, i, path, err):
        if i != self.index or not self.isVisible():
            return
        if err:
            self.show_message(self.items[i]["name"], "✕ " + err); return
        self.show_file(path, self.items[i]["name"])

    # ------------------------------------------------ content
    def _stop(self):
        if isinstance(self.widget, MediaView):
            self.widget.stop()
        if self.widget is not None:
            self.body.removeWidget(self.widget); self.widget.deleteLater(); self.widget = None

    def show_file(self, path, name):
        self._stop()
        self.path, self.name = path, name
        self.title.setText(name); self.setWindowTitle(name)
        kindv = what(path, name)
        info = [size(os.path.getsize(path))]
        try:
            w = self.make(kindv, path, name)
        except Exception as e:
            w = self.message_widget(name, str(e) or type(e).__name__)
            kindv = "other"
        self.widget = w; self.body.addWidget(w); self.body.setCurrentWidget(w)
        extra = w.info() if hasattr(w, "info") else ""
        self.kindv = kindv
        self.sub.setText(" · ".join([x for x in info + [extra] if x]) + self.pos_text())
        zoomable = kindv in ("image", "pdf") and not (kindv == "image" and getattr(w, "movie", None))
        for b in (self.zout, self.zfit, self.zin):
            b.setVisible(zoomable)
        for b in (self.pgup, self.pgdn):
            b.setVisible(kindv == "pdf" and getattr(w, "pages", 1) > 1)
        if kindv == "pdf":
            w.changed = lambda: self.sub.setText(size(os.path.getsize(path)) + " · " + w.info() + self.pos_text())
        self._nav_buttons()

    def _nav_buttons(self):
        self.prev.setVisible(len(self.items) > 1); self.next.setVisible(len(self.items) > 1)
        self.prev.setEnabled(self.index > 0); self.next.setEnabled(self.index < len(self.items) - 1)
        self.dl.setVisible(self.on_download is not None)
        if self.path is None:
            for b in (self.zout, self.zfit, self.zin, self.pgup, self.pgdn):
                b.setVisible(False)

    def pos_text(self):
        return f"  ·  {num(self.index + 1)}/{num(len(self.items))}" if len(self.items) > 1 else ""

    def make(self, k, path, name):
        if k == "image":
            return ImageView(path)
        if k == "media":
            try:
                return MediaView(path, mime(name).startswith("audio") or ext(name) in ("mp3", "m4a", "aac", "ogg", "oga", "opus", "wav", "flac", "wma", "amr"), self.C)
            except ImportError:
                raise ValueError(t("ভিডিও/অডিও চালাতে দরকার: sudo apt install python3-pyqt5.qtmultimedia gstreamer1.0-libav",
                                   "To play video/audio install: sudo apt install python3-pyqt5.qtmultimedia gstreamer1.0-libav"))
        if k == "pdf":
            return PdfView(path)
        if k == "text":
            w = QPlainTextEdit(); w.setReadOnly(True); w.setFont(QFont("monospace", 10)); w.setLineWrapMode(QPlainTextEdit.NoWrap if ext(name) not in ("txt", "md", "log", "srt", "lrc", "nfo") else QPlainTextEdit.WidgetWidth)
            s = read_text(path)
            if ext(name) == "json":
                try:
                    import json
                    s = json.dumps(json.loads(s), ensure_ascii=False, indent=2)
                except Exception:
                    pass
            w.setPlainText(s)
            w.info = lambda: f"{num(s.count(chr(10)) + 1)} {t('লাইন', 'lines')}" + (" · " + t("প্রথম ৪ MB", "first 4 MB") if os.path.getsize(path) > MAX_TEXT else "")
            return w
        if k in ("markdown", "html", "document", "slides"):
            w = QTextBrowser(); w.setOpenExternalLinks(True)
            if k == "markdown":
                w.setMarkdown(read_text(path))
            elif k == "html":
                w.setHtml(read_text(path))
            elif k == "slides":
                w.setHtml(pptx_html(path) if ext(name) == "pptx" else odf_html(path))
            else:
                e = ext(name)
                if e == "docx":
                    w.setHtml(docx_html(path))
                elif e == "odt":
                    w.setHtml(odf_html(path))
                elif e == "rtf":
                    s = read_text(path)
                    s = re.sub(r"\\par[d]?", "\n", s); s = re.sub(r"\{\\\*[^{}]*\}|\\[a-z]+-?\d* ?|[{}]", "", s)
                    w.setPlainText(s.strip())
                else:
                    raise ValueError(t("পুরোনো .doc ফরম্যাট ভেতরে দেখানো যায় না।", "Old .doc files can't be shown inside."))
            return w
        if k == "table":
            with open(path, newline="", encoding="utf-8-sig", errors="replace") as f:
                rows = []
                for i, r in enumerate(csv.reader(f, delimiter="\t" if ext(name) == "tsv" else ",")):
                    rows.append(r)
                    if i >= 5000:
                        break
            w = table_widget(rows[1:], rows[0] if rows else None)
            w.info = lambda: f"{num(max(0, len(rows) - 1))} {t('সারি', 'rows')}"
            return w
        if k == "sheet":
            rows = xlsx_rows(path) if ext(name) == "xlsx" else []
            if not rows:
                raise ValueError(t("এই শিট ভেতরে দেখানো যায়নি।", "Can't show this sheet inside."))
            w = table_widget(rows); w.info = lambda: f"{num(len(rows))} {t('সারি', 'rows')}"
            return w
        if k == "archive":
            items = archive_list(path, name)
            rows = [[n, "" if d else size(s)] for n, s, d in items]
            w = table_widget(rows, [t("নাম", "Name"), t("সাইজ", "Size")])
            w.horizontalHeader().setSectionResizeMode(0, QHeaderView.Stretch)
            w.info = lambda: f"{num(len(items))} {t('টি আইটেম', 'items')}"
            return w
        return self.message_widget(name, None)

    def message_widget(self, name, err):
        w = QWidget(); v = QVBoxLayout(w); v.setAlignment(Qt.AlignCenter); v.setSpacing(10)
        k = kind(name)
        ic = QLabel(); ic.setPixmap(icons.tile(k, icons.KIND_COLOR.get(k, "#6B7280"), self.C["card2"], 120)); ic.setAlignment(Qt.AlignCenter); v.addWidget(ic)
        n = QLabel(name); n.setStyleSheet("font-size: 18px; font-weight: 700;"); n.setAlignment(Qt.AlignCenter); n.setWordWrap(True); v.addWidget(n)
        s = QLabel(err or t("এই ধরনের ফাইল ভেতরে দেখানো যায় না। নিচের বোতামে আপনার কম্পিউটারের অ্যাপে খুলুন।",
                            "This kind of file can't be shown inside. Open it with an app on your computer."))
        s.setObjectName("sub"); s.setAlignment(Qt.AlignCenter); s.setWordWrap(True); s.setMaximumWidth(520); v.addWidget(s, 0, Qt.AlignHCenter)
        b = QPushButton("  " + t("অন্য অ্যাপে খুলুন", "Open in another app")); b.setObjectName("primary"); b.setCursor(Qt.PointingHandCursor)
        b.setIcon(icons.icon("external", self.C["on"])); b.clicked.connect(self.external); v.addSpacing(6); v.addWidget(b, 0, Qt.AlignHCenter)
        return w

    def show_message(self, name, err):
        self._stop(); w = self.message_widget(name, err); self.widget = w; self.body.addWidget(w); self.body.setCurrentWidget(w)

    # ------------------------------------------------ actions
    def zoom(self, f):
        w = self.widget
        if hasattr(w, "zoom_by"):
            w.fit() if f == 0 else w.zoom_by(f)

    def page(self, d):
        if isinstance(self.widget, PdfView):
            self.widget.go(d)

    def space(self):
        if isinstance(self.widget, MediaView):
            self.widget.toggle()
        elif isinstance(self.widget, PdfView):
            self.widget.go(1)
        else:
            self.step(1)

    def external(self):
        if self.path:
            QDesktopServices.openUrl(QUrl.fromLocalFile(self.path))

    def download(self):
        if self.on_download and self.items:
            self.on_download(self.items[self.index])

    def closeEvent(self, e):
        self._stop(); super().closeEvent(e)
