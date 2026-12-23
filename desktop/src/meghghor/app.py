"""মেঘঘর ডেস্কটপ: main window (sidebar + pages), login screens, dialogs."""
import os, subprocess, sys, time
from PyQt5.QtCore import Qt, QObject, pyqtSignal, QTimer, QSize, QUrl, QPoint
from PyQt5.QtGui import QFontDatabase, QFont, QPixmap, QIcon, QColor, QPainter, QDesktopServices, QKeySequence
from PyQt5.QtWidgets import (QApplication, QMainWindow, QWidget, QVBoxLayout, QHBoxLayout, QLabel, QPushButton, QLineEdit, QStackedWidget,
                             QListWidget, QListWidgetItem, QFileDialog, QMenu, QInputDialog, QMessageBox, QProgressBar, QScrollArea, QFrame,
                             QAbstractItemView, QCheckBox, QComboBox, QSizePolicy, QGraphicsDropShadowEffect, QGridLayout, QDialog,
                             QShortcut, QSystemTrayIcon, QTextBrowser)
import threading
from . import updater
from .viewer import Viewer
from . import icons
from .core import Prefs, t, num, size, date, kind, folder_label, APP_NAME, VERSION, CACHE_DIR
from .cloud import Cloud, Job

HERE = os.path.dirname(os.path.abspath(__file__))

LIGHT = dict(bg="#F5F6F8", side="#FFFFFF", card="#FFFFFF", card2="#F0F1F4", ink="#111318", sub="#6B7280", line="#ECEEF2",
             accent="#111318", on="#FFFFFF", hero="#15171C", heroSub="#B3FFFFFF", ok="#22C55E", err="#E5484D", sel="#E9EBEF")
DARK = dict(bg="#0E0F12", side="#15171B", card="#17191E", card2="#22252C", ink="#F2F3F5", sub="#9AA0AB", line="#262A31",
            accent="#F2F3F5", on="#111318", hero="#22252C", heroSub="#B3FFFFFF", ok="#22C55E", err="#FF5470", sel="#2A2E36")


def C():
    return DARK if Prefs.get("theme", "light") == "dark" else LIGHT


def qss():
    c = C()
    return f"""
    * {{ font-family: 'Hind Siliguri'; color: {c['ink']}; }}
    QMainWindow, #root {{ background: {c['bg']}; }}
    #side {{ background: {c['side']}; border-right: 1px solid {c['line']}; }}
    #nav {{ text-align: left; padding: 10px 16px; border: none; border-radius: 22px; font-size: 15px; font-weight: 600; color: {c['ink']}; background: transparent; }}
    #nav:hover {{ background: {c['card2']}; }}
    #nav:checked {{ background: {c['accent']}; color: {c['on']}; }}
    #title {{ font-size: 30px; font-weight: 700; }}
    #h2 {{ font-size: 19px; font-weight: 700; }}
    #sub {{ color: {c['sub']}; font-size: 13.5px; }}
    #card {{ background: {c['card']}; border-radius: 24px; }}
    #hero {{ background: {c['hero']}; border-radius: 28px; }}
    #hero QLabel {{ color: white; }}
    #heroSub {{ color: rgba(255,255,255,0.7); font-size: 13.5px; }}
    QPushButton#primary {{ background: {c['accent']}; color: {c['on']}; border: none; border-radius: 22px; padding: 10px 20px; font-size: 14.5px; font-weight: 700; }}
    QPushButton#primary:hover {{ opacity: 0.9; }}
    QPushButton#tonal {{ background: {c['card2']}; border: none; border-radius: 22px; padding: 10px 18px; font-size: 14.5px; font-weight: 700; }}
    QPushButton#tonal:hover {{ background: {c['sel']}; }}
    QPushButton#white {{ background: white; color: #111318; border: none; border-radius: 22px; padding: 10px 20px; font-size: 14.5px; font-weight: 700; }}
    QPushButton#ghost {{ background: rgba(255,255,255,0.12); color: white; border: none; border-radius: 22px; padding: 10px 18px; font-size: 14.5px; font-weight: 700; }}
    QPushButton#round {{ background: {c['accent']}; border: none; border-radius: 21px; min-width: 42px; max-width: 42px; min-height: 42px; max-height: 42px; }}
    QPushButton#danger {{ background: transparent; color: {c['err']}; border: 1px solid {c['line']}; border-radius: 22px; padding: 10px 18px; font-weight: 700; }}
    QPushButton#chip {{ background: {c['card']}; border: 1px solid {c['line']}; border-radius: 17px; padding: 6px 12px; min-width: 30px; font-size: 13px; font-weight: 600; }}
    QPushButton#chip:checked {{ background: {c['accent']}; color: {c['on']}; border-color: {c['accent']}; }}
    QPushButton#crumb {{ background: transparent; border: none; font-size: 14px; font-weight: 700; color: {c['sub']}; padding: 4px 6px; }}
    QPushButton#crumb:hover {{ color: {c['ink']}; }}
    QLineEdit {{ background: {c['card']}; border: 1px solid {c['line']}; border-radius: 22px; padding: 10px 18px; font-size: 15px; selection-background-color: {c['accent']}; selection-color: {c['on']}; }}
    QLineEdit:focus {{ border: 1.5px solid {c['accent']}; }}
    QListWidget {{ background: transparent; border: none; outline: none; }}
    QListWidget::item {{ border-radius: 18px; padding: 6px; color: {c['ink']}; }}
    QListWidget::item:hover {{ background: {c['card2']}; }}
    QListWidget::item:selected {{ background: {c['sel']}; color: {c['ink']}; }}
    QScrollArea {{ background: transparent; border: none; }}
    QScrollArea > QWidget > QWidget {{ background: transparent; }}
    QComboBox::drop-down {{ border: none; width: 24px; }}
    QComboBox QAbstractItemView {{ background: {c['card']}; border: 1px solid {c['line']}; selection-background-color: {c['card2']}; selection-color: {c['ink']}; outline: none; }}
    QCheckBox::indicator {{ width: 44px; height: 24px; border-radius: 12px; background: {c['card2']}; border: 1px solid {c['line']}; }}
    QCheckBox::indicator:checked {{ background: {c['accent']}; border-color: {c['accent']}; }}
    QScrollBar:vertical {{ background: transparent; width: 10px; margin: 4px; }}
    QScrollBar::handle:vertical {{ background: {c['line']}; border-radius: 4px; min-height: 30px; }}
    QScrollBar::add-line, QScrollBar::sub-line {{ height: 0; }}
    QProgressBar {{ background: {c['card2']}; border: none; border-radius: 4px; max-height: 8px; text-align: center; }}
    QProgressBar::chunk {{ background: {c['accent']}; border-radius: 4px; }}
    QMenu {{ background: {c['card']}; border: 1px solid {c['line']}; border-radius: 14px; padding: 6px; }}
    QMenu::item {{ padding: 8px 22px 8px 14px; border-radius: 10px; font-size: 14px; }}
    QMenu::item:selected {{ background: {c['card2']}; color: {c['ink']}; }}
    QCheckBox {{ font-size: 14.5px; spacing: 10px; }}
    QComboBox {{ background: {c['card2']}; border: none; border-radius: 14px; padding: 6px 14px; font-size: 14px; }}
    QToolTip {{ background: {c['hero']}; color: white; border: none; padding: 6px; border-radius: 8px; }}
    QDialog, QMessageBox, QInputDialog {{ background: {c['card']}; }}
    """


class Bridge(QObject):
    """Runs callbacks from the Telegram thread on the UI thread."""
    sig = pyqtSignal(object)
    jobs = pyqtSignal()
    cloud = pyqtSignal()

    def __init__(self):
        super().__init__()
        self.sig.connect(lambda f: f())
        self._jt = 0

    def call(self, f):
        self.sig.emit(f)

    def jobs_changed(self):
        self.jobs.emit()

    def cloud_changed(self):
        self.cloud.emit()


# ---------------------------------------------------------------- small widgets
def label(text, name=None, wrap=False):
    l = QLabel(text)
    if name:
        l.setObjectName(name)
    l.setWordWrap(wrap)
    return l


def button(text, style="primary", icon=None, cb=None, fg=None):
    b = QPushButton(text)
    b.setObjectName(style); b.setCursor(Qt.PointingHandCursor)
    if icon:
        col = fg or (C()["on"] if style in ("primary", "round") else "white" if style == "ghost" else "#111318" if style == "white" else C()["ink"])
        b.setIcon(icons.icon(icon, col)); b.setIconSize(QSize(20, 20))
    if cb:
        b.clicked.connect(cb)
    return b


def round_btn(icon, tip, cb):
    b = button("", "round", icon, cb); b.setToolTip(tip); b.setIconSize(QSize(22, 22))
    return b


def card(name="card"):
    f = QFrame(); f.setObjectName(name)
    return f


def shadow(w, blur=24, alpha=18):
    e = QGraphicsDropShadowEffect(); e.setBlurRadius(blur); e.setOffset(0, 4); e.setColor(QColor(0, 0, 0, alpha))
    w.setGraphicsEffect(e)


def ask(parent, title, prompt, value="", password=False):
    d = QInputDialog(parent); d.setWindowTitle(title); d.setLabelText(prompt); d.setTextValue(value)
    if password:
        d.setTextEchoMode(QLineEdit.Password)
    d.setOkButtonText(t("ঠিক আছে", "OK")); d.setCancelButtonText(t("বাতিল", "Cancel"))
    return d.textValue().strip() if d.exec_() else None


def confirm(parent, title, text, yes):
    m = QMessageBox(parent); m.setWindowTitle(title); m.setText(text); m.setIcon(QMessageBox.Question)
    y = m.addButton(yes, QMessageBox.AcceptRole); m.addButton(t("বাতিল", "Cancel"), QMessageBox.RejectRole)
    m.exec_()
    return m.clickedButton() == y


def toast(win, text):
    l = QLabel(text, win); l.setStyleSheet(f"background:{C()['hero']}; color:white; padding:10px 18px; border-radius:18px; font-size:14px;")
    l.adjustSize(); l.move((win.width() - l.width()) // 2, win.height() - l.height() - 30); l.show(); l.raise_()
    QTimer.singleShot(2600, l.deleteLater)


def open_path(p):
    QDesktopServices.openUrl(QUrl.fromLocalFile(p))


class Toggle(QCheckBox):
    """iOS-style switch."""
    def __init__(self):
        super().__init__(); self.setCursor(Qt.PointingHandCursor); self.setFixedSize(50, 30)

    def hitButton(self, pos):
        return self.rect().contains(pos)

    def paintEvent(self, e):
        p = QPainter(self); p.setRenderHint(QPainter.Antialiasing); c = C()
        p.setPen(Qt.NoPen); p.setBrush(QColor(c["accent"] if self.isChecked() else c["card2"]))
        p.drawRoundedRect(1, 3, 48, 24, 12, 12)
        p.setBrush(QColor(c["on"] if self.isChecked() else "#FFFFFF"))
        x = 27 if self.isChecked() else 4
        p.drawEllipse(x, 6, 18, 18); p.end()


# ---------------------------------------------------------------- file list
class FileList(QListWidget):
    """Grid or list of folders and files with thumbnails, drag-and-drop upload and a context menu."""

    def __init__(self, win, trash=False):
        super().__init__()
        self.win = win; self.trash = trash
        self.setSelectionMode(QAbstractItemView.ExtendedSelection)
        self.setAcceptDrops(True); self.setDragEnabled(False)
        self.setContextMenuPolicy(Qt.CustomContextMenu)
        self.customContextMenuRequested.connect(self.menu)
        self.itemDoubleClicked.connect(self.open_item)
        self.set_grid(Prefs.get("grid", True))
        self.thumbs = {}

    def set_grid(self, g):
        self.grid = g
        if g:
            self.setViewMode(QListWidget.IconMode); self.setIconSize(QSize(112, 112)); self.setGridSize(QSize(150, 172))
            self.setResizeMode(QListWidget.Adjust); self.setMovement(QListWidget.Static); self.setSpacing(6); self.setWordWrap(True)
        else:
            self.setViewMode(QListWidget.ListMode); self.setIconSize(QSize(44, 44)); self.setGridSize(QSize()); self.setSpacing(2)

    def fill(self, folders, files):
        self.clear()
        c = C()
        for p in folders:
            nm = folder_label(p.rsplit("/", 1)[-1])
            n = self.win.cloud.db.folder_count(p)
            it = QListWidgetItem(QIcon(icons.tile("folder", "#FFFFFF" if False else c["ink"], c["card2"])), nm if self.grid else f"{nm}\n{num(n)} {t('টি ফাইল', 'files')}")
            it.setData(Qt.UserRole, ("folder", p)); it.setToolTip(p)
            self.addItem(it)
        for f in files:
            k = kind(f["name"], f["mime"])
            pm = icons.tile("lock" if f["enc"] else k, icons.KIND_COLOR.get(k, "#6B7280"), c["card2"])
            sub = f"{size(f['size'])} · {date(f['date'])}" + (" · ★" if f["star"] else "")
            it = QListWidgetItem(QIcon(pm), f["name"] if self.grid else f"{f['name']}\n{sub}")
            it.setData(Qt.UserRole, ("file", f)); it.setToolTip(f"{f['name']}\n{sub}")
            self.addItem(it)
            if f["thumb"] and not f["enc"]:
                self.load_thumb(it, f)

    def load_thumb(self, it, f):
        p = os.path.join(CACHE_DIR, "thumbs", f["grp"] + ".jpg")
        if os.path.exists(p):
            self.set_thumb(it, p); return
        if not self.win.cloud.client:
            return

        def done(r, e):
            if r and not e:
                try:
                    self.set_thumb(it, r)
                except RuntimeError:
                    pass
        self.win.cloud.run(self.win.cloud.thumb(f), done)

    def set_thumb(self, it, path):
        src = QPixmap(path)
        if src.isNull():
            return
        s = 128
        src = src.scaled(s, s, Qt.KeepAspectRatioByExpanding, Qt.SmoothTransformation)
        pm = QPixmap(s, s); pm.fill(Qt.transparent)
        p = QPainter(pm); p.setRenderHint(QPainter.Antialiasing)
        from PyQt5.QtGui import QPainterPath
        path = QPainterPath(); path.addRoundedRect(0, 0, s, s, 30, 30); p.setClipPath(path)
        p.drawPixmap((s - src.width()) // 2, (s - src.height()) // 2, src); p.end()
        it.setIcon(QIcon(pm))

    def selected(self):
        return [i.data(Qt.UserRole) for i in self.selectedItems()]

    def open_item(self, it):
        typ, v = it.data(Qt.UserRole)
        if typ == "folder":
            self.win.cloud_page.go(v)
        elif self.trash:
            self.menu(self.mapFromGlobal(self.cursor().pos()))
        else:
            sib = [self.item(i).data(Qt.UserRole)[1] for i in range(self.count()) if self.item(i).data(Qt.UserRole)[0] == "file"]
            self.win.open_file(v, sib)

    def menu(self, pos):
        sel = self.selected()
        if not sel:
            return
        m = QMenu(self); c = C()["ink"]
        files = [v for typ, v in sel if typ == "file"]
        if self.trash:
            m.addAction(icons.icon("restore", c), t("ফিরিয়ে আনুন", "Restore"), lambda: self.win.restore(files))
            m.addAction(icons.icon("trash", C()["err"]), t("স্থায়ীভাবে মুছুন", "Delete forever"), lambda: self.win.purge(files))
        else:
            if len(sel) == 1 and sel[0][0] == "file":
                f = sel[0][1]
                m.addAction(icons.icon("eye", c), t("খুলুন", "Open"), lambda: self.open_item(self.selectedItems()[0]))
                m.addAction(icons.icon("external", c), t("অন্য অ্যাপে খুলুন", "Open in another app"), lambda: self.win.open_external(f))
            if files:
                m.addAction(icons.icon("download", c), t("ডাউনলোড", "Download"), lambda: self.win.download(files))
            if len(sel) == 1:
                m.addAction(icons.icon("edit", c), t("নাম বদলান", "Rename"), lambda: self.win.rename(sel[0]))
            if files:
                m.addAction(icons.icon("move", c), t("অন্য ফোল্ডারে সরান", "Move to folder"), lambda: self.win.move(files))
                allstar = all(f["star"] for f in files)
                m.addAction(icons.icon("star", c), t("স্টার সরান", "Remove star") if allstar else t("স্টার দিন", "Add star"), lambda: self.win.star(files, not allstar))
                m.addSeparator()
                m.addAction(icons.icon("trash", C()["err"]), t("রিসাইকেল বিনে সরান", "Move to recycle bin"), lambda: self.win.trash(files))
        m.exec_(self.viewport().mapToGlobal(pos))

    # drag and drop from the file manager
    def dragEnterEvent(self, e):
        if e.mimeData().hasUrls() and not self.trash:
            e.acceptProposedAction()

    def dragMoveEvent(self, e):
        if e.mimeData().hasUrls() and not self.trash:
            e.acceptProposedAction()

    def dropEvent(self, e):
        paths = [u.toLocalFile() for u in e.mimeData().urls() if u.isLocalFile()]
        self.win.upload_paths(paths, self.win.cloud_page.path)


# ---------------------------------------------------------------- pages
class Page(QWidget):
    def __init__(self, win):
        super().__init__(); self.win = win
        self.lay = QVBoxLayout(self); self.lay.setContentsMargins(36, 30, 36, 24); self.lay.setSpacing(16)

    def header(self, title, subtitle=None, buttons=()):
        h = QHBoxLayout(); v = QVBoxLayout(); v.setSpacing(2)
        v.addWidget(label(title, "title"))
        if subtitle is not None:
            self.subtitle = label(subtitle, "sub"); v.addWidget(self.subtitle)
        h.addLayout(v); h.addStretch(1)
        for b in buttons:
            h.addWidget(b)
        self.lay.addLayout(h)

    def refresh(self):
        pass


class HomePage(Page):
    def __init__(self, win):
        super().__init__(win)
        hr = time.localtime().tm_hour
        greet = t("শুভ রাত্রি", "Good night") if hr < 5 else t("শুভ সকাল", "Good morning") if hr < 12 else t("শুভ দুপুর", "Good afternoon") if hr < 16 else t("শুভ বিকেল", "Good afternoon") if hr < 19 else t("শুভ সন্ধ্যা", "Good evening")
        self.header(greet, t("আপনার Telegram-এ আনলিমিটেড ক্লাউড", "Unlimited cloud in your Telegram"))
        # hero
        hero = card("hero"); hl = QVBoxLayout(hero); hl.setContentsMargins(26, 24, 26, 24); hl.setSpacing(16)
        top = QHBoxLayout()
        lg = QLabel(); lg.setPixmap(icons.emblem(56)); top.addWidget(lg)
        tv = QVBoxLayout(); tv.setSpacing(0)
        tv.addWidget(label(t("মেঘঘর ক্লাউড", "Meghghor Cloud"), "h2"))
        self.status = label("● " + t("Telegram-এ যুক্ত", "Connected to Telegram"), "heroSub"); tv.addWidget(self.status)
        top.addSpacing(12); top.addLayout(tv); top.addStretch(1)
        cv = QVBoxLayout(); cv.setSpacing(0)
        self.count = label("0"); self.count.setStyleSheet("font-size: 40px; font-weight: 700; color: white;"); self.count.setAlignment(Qt.AlignRight)
        self.total = label("", "heroSub"); self.total.setAlignment(Qt.AlignRight)
        cv.addWidget(self.count); cv.addWidget(self.total); top.addLayout(cv)
        hl.addLayout(top)
        line = QFrame(); line.setFixedHeight(1); line.setStyleSheet("background: rgba(255,255,255,0.12);"); hl.addWidget(line)
        br = QHBoxLayout(); br.setSpacing(10)
        br.addWidget(button(t("ফাইল আপলোড", "Upload files"), "white", "upload", lambda: win.pick_upload()))
        br.addWidget(button(t("ফোল্ডার আপলোড", "Upload folder"), "ghost", "folder", lambda: win.pick_folder_upload()))
        br.addWidget(button(t("সিঙ্ক", "Sync"), "ghost", "sync", lambda: win.sync()))
        br.addWidget(button(t("ফাইল খুলুন", "Open file"), "ghost", "open", lambda: win.open_local()))
        br.addStretch(1)
        hl.addLayout(br)
        self.lay.addWidget(hero)
        # quick tiles
        g = QHBoxLayout(); g.setSpacing(14)
        self.tiles = {}
        for k, ic, bn, en_ in (("image", "image", "ছবি", "Photos"), ("video", "video", "ভিডিও", "Videos"), ("doc", "doc", "ডকুমেন্ট", "Documents"), ("music", "music", "অডিও", "Audio")):
            c = card(); c.setCursor(Qt.PointingHandCursor); cl = QVBoxLayout(c); cl.setContentsMargins(18, 16, 18, 16)
            i = QLabel(); i.setPixmap(icons.tile(ic, icons.KIND_COLOR[k], C()["card2"], 44)); cl.addWidget(i)
            cl.addWidget(label(t(bn, en_), "h2"))
            n = label("", "sub"); cl.addWidget(n); self.tiles[k] = n
            c.mousePressEvent = lambda e, k=k: win.show_filter(k)
            g.addWidget(c)
        self.lay.addLayout(g)
        # recent
        rh = QHBoxLayout(); rh.addWidget(label(t("সাম্প্রতিক", "Recent"), "h2")); rh.addStretch(1)
        rh.addWidget(button(t("সব দেখুন", "See all"), "tonal", None, lambda: win.nav_to(1)))
        self.lay.addLayout(rh)
        self.recent = FileList(win); self.recent.setMinimumHeight(190)
        self.lay.addWidget(self.recent, 1)

    def refresh(self):
        db = self.win.cloud.db
        n, s = db.stats()
        self.count.setText(num(n)); self.total.setText(t("টি ফাইল · ", "files · ") + size(s))
        me = self.win.cloud.me
        self.status.setText("● " + (t("Telegram-এ যুক্ত", "Connected to Telegram") + (f" · {me.first_name}" if me else "")))
        for k, w in self.tiles.items():
            cond = {"image": "mime LIKE 'image%'", "video": "mime LIKE 'video%'", "music": "mime LIKE 'audio%'",
                    "doc": "(mime LIKE '%pdf%' OR mime LIKE '%document%' OR mime LIKE 'text%' OR mime LIKE '%sheet%' OR mime LIKE '%presentation%' OR mime LIKE '%msword%')"}[k]
            r = db.q(f"SELECT COUNT(*) n, COALESCE(SUM(size),0) s FROM files WHERE {cond} AND folder NOT LIKE '/.trash%'")[0]
            w.setText(f"{num(r['n'])} · {size(r['s'])}")
        self.recent.fill([], db.files("folder NOT LIKE '/.trash%'", (), "date DESC LIMIT 14"))


class CloudPage(Page):
    FILTERS = [("all", "সব", "All"), ("star", "স্টার", "Starred"), ("image", "ছবি", "Photos"), ("video", "ভিডিও", "Videos"),
               ("doc", "ডকুমেন্ট", "Documents"), ("music", "অডিও", "Audio"), ("enc", "লক করা", "Locked")]

    def __init__(self, win):
        super().__init__(win)
        self.path = "/"; self.filter = "all"; self.sort = 0
        self.view_btn = round_btn("list" if Prefs.get("grid", True) else "grid", t("ভিউ", "View"), self.toggle_view)
        self.header(t("ক্লাউড", "Cloud"), None, [round_btn("sort", t("সাজান", "Sort"), self.sort_menu), self.view_btn,
                                                  round_btn("plus", t("নতুন ফোল্ডার", "New folder"), win.new_folder),
                                                  round_btn("upload", t("আপলোড", "Upload"), win.pick_upload)])
        for b in self.lay.itemAt(0).layout().children():
            pass
        self.search = QLineEdit(); self.search.setPlaceholderText(t("ক্লাউডে খুঁজুন…", "Search the cloud…"))
        self.search.addAction(icons.icon("search", C()["sub"]), QLineEdit.LeadingPosition)
        self.search.textChanged.connect(lambda: self.refresh())
        self.lay.addWidget(self.search)
        fr = QHBoxLayout(); fr.setSpacing(8); self.chips = {}
        for k, bn, en_ in self.FILTERS:
            b = button(t(bn, en_), "chip"); b.setCheckable(True); b.setChecked(k == "all")
            b.clicked.connect(lambda _, k=k: self.set_filter(k)); fr.addWidget(b); self.chips[k] = b
        fr.addStretch(1)
        self.lay.addLayout(fr)
        self.crumbs = QHBoxLayout(); self.crumbs.setSpacing(0); self.lay.addLayout(self.crumbs)
        self.list = FileList(win); self.lay.addWidget(self.list, 1)
        self.empty = label("", "sub"); self.empty.setAlignment(Qt.AlignCenter); self.lay.addWidget(self.empty)

    def toggle_view(self):
        g = not Prefs.get("grid", True); Prefs.put("grid", g)
        self.view_btn.setIcon(icons.icon("list" if g else "grid", C()["on"]))
        self.list.set_grid(g); self.refresh()

    def sort_menu(self):
        m = QMenu(self)
        for i, (bn, en_) in enumerate((("নতুন আগে", "Newest first"), ("নাম অনুযায়ী", "By name"), ("বড় আগে", "Largest first"))):
            a = m.addAction(("✓  " if i == self.sort else "    ") + t(bn, en_)); a.triggered.connect(lambda _, i=i: (setattr(self, "sort", i), self.refresh()))
        m.exec_(self.cursor().pos())

    def set_filter(self, k):
        self.filter = k
        for kk, b in self.chips.items():
            b.setChecked(kk == k)
        self.refresh()

    def go(self, path):
        self.path = path; self.filter = "all"; self.search.blockSignals(True); self.search.clear(); self.search.blockSignals(False)
        for kk, b in self.chips.items():
            b.setChecked(kk == "all")
        self.refresh()

    def paint_crumbs(self, flat):
        while self.crumbs.count():
            w = self.crumbs.takeAt(0).widget()
            if w:
                w.deleteLater()
        parts = ["/"]
        if not flat:
            acc = ""
            for s in self.path.split("/"):
                if s:
                    acc += "/" + s; parts.append(acc)
        for i, p in enumerate(parts):
            nm = t("☁ আমার ক্লাউড", "☁ My cloud") if p == "/" else folder_label(p.rsplit("/", 1)[-1])
            b = button(nm, "crumb"); b.clicked.connect(lambda _, p=p: self.go(p))
            if i == len(parts) - 1:
                b.setStyleSheet(f"color: {C()['ink']};")
            self.crumbs.addWidget(b)
            if i < len(parts) - 1:
                self.crumbs.addWidget(label("›", "sub"))
        self.crumbs.addStretch(1)

    def refresh(self):
        db = self.win.cloud.db
        q = self.search.text().strip()
        flat = self.filter != "all" or bool(q)
        order = ["date DESC", "name COLLATE NOCASE", "size DESC"][self.sort]
        if not flat:
            folders = db.subfolders(self.path)
            files = db.files("folder=?", (self.path,), order)
        else:
            w, a = ["folder NOT LIKE '/.trash%'"], []
            if q:
                w.append("name LIKE ?"); a.append(f"%{q}%")
            w.append({"all": "1", "star": "star=1", "image": "mime LIKE 'image%'", "video": "mime LIKE 'video%'", "music": "mime LIKE 'audio%'", "enc": "enc=1",
                      "doc": "(mime LIKE '%pdf%' OR mime LIKE '%document%' OR mime LIKE 'text%' OR mime LIKE '%sheet%' OR mime LIKE '%presentation%' OR mime LIKE '%msword%')"}[self.filter])
            folders, files = [], db.files(" AND ".join(w), tuple(a), order)
        self.list.fill(folders, files)
        self.paint_crumbs(flat)
        total = db.stats()[0]
        self.empty.setText("" if folders or files else (t("এখানে কিছু নেই", "Nothing here") if total else
                           t("এখনো কোনো ফাইল নেই। ফাইল টেনে এনে এখানে ছাড়ুন, বা আপলোড চাপুন।", "No files yet. Drag files here, or press Upload.")))
        self.empty.setVisible(not (folders or files))


class PhotosPage(Page):
    def __init__(self, win):
        super().__init__(win)
        self.header(t("ছবি ও ভিডিও", "Photos & videos"), "")
        self.list = FileList(win); self.list.set_grid(True); self.lay.addWidget(self.list, 1)

    def refresh(self):
        fs = self.win.cloud.db.files("(mime LIKE 'image%' OR mime LIKE 'video%') AND folder NOT LIKE '/.trash%'", (), "COALESCE(NULLIF(mtime,0),date) DESC")
        self.subtitle.setText(t("ক্লাউডে ", "In the cloud: ") + num(len(fs)) + t("টি ছবি-ভিডিও", " photos & videos"))
        self.list.fill([], fs)


class BinPage(Page):
    def __init__(self, win):
        super().__init__(win)
        self.header(t("রিসাইকেল বিন", "Recycle bin"), t("মুছে ফেলা ফাইল এখানে থাকে। ফিরিয়ে আনতে পারবেন, বা স্থায়ীভাবে Telegram থেকে মুছতে পারবেন।",
                                                       "Deleted files stay here. Restore them, or delete them from Telegram forever."),
                    [button(t("সব ফিরিয়ে আনুন", "Restore all"), "tonal", "restore", lambda: win.restore(self.all())),
                     button(t("বিন খালি করুন", "Empty bin"), "danger", None, lambda: win.purge(self.all()))])
        self.list = FileList(win, trash=True); self.lay.addWidget(self.list, 1)
        self.empty = label(t("রিসাইকেল বিন খালি", "Recycle bin is empty"), "sub"); self.empty.setAlignment(Qt.AlignCenter); self.lay.addWidget(self.empty)

    def all(self):
        return self.win.cloud.db.files("folder LIKE '/.trash%'")

    def refresh(self):
        fs = self.all(); self.list.fill([], fs); self.empty.setVisible(not fs)


class TransfersPage(Page):
    def __init__(self, win):
        super().__init__(win)
        self.header(t("আপলোড ও ডাউনলোড", "Uploads & downloads"), t("চলমান, ব্যর্থ ও সম্পন্ন কাজ", "Running, failed and finished tasks"),
                    [button(t("সম্পন্ন মুছুন", "Clear finished"), "tonal", "check", self.clear)])
        self.box = QVBoxLayout(); self.box.setSpacing(10); self.box.setContentsMargins(0, 0, 8, 0); self.box.addStretch(1)
        w = QWidget(); w.setLayout(self.box)
        sa = QScrollArea(); sa.setWidgetResizable(True); sa.setWidget(w); self.lay.addWidget(sa, 1)
        self.rows = {}
        win.bridge.jobs.connect(self.refresh)

    def clear(self):
        self.win.cloud.jobs = [j for j in self.win.cloud.jobs if j.status in ("wait", "run")]
        self.refresh()

    def refresh(self):
        jobs = self.win.cloud.jobs
        ids = {j.id for j in jobs}
        for jid in list(self.rows):
            if jid not in ids:
                self.rows.pop(jid)[0].deleteLater()
        if not jobs and not self.rows:
            if not hasattr(self, "emptyl"):
                self.emptyl = label(t("কোনো কাজ নেই ✓", "No tasks ✓"), "sub"); self.emptyl.setAlignment(Qt.AlignCenter); self.box.insertWidget(0, self.emptyl)
            self.emptyl.show()
        elif hasattr(self, "emptyl"):
            self.emptyl.hide()
        for j in jobs:
            if j.id not in self.rows:
                c = card(); cl = QHBoxLayout(c); cl.setContentsMargins(16, 12, 16, 12)
                ic = QLabel(); ic.setPixmap(icons.tile("upload" if j.kind == "up" else "download", C()["ink"], C()["card2"], 44)); cl.addWidget(ic)
                v = QVBoxLayout(); nm = label(j.name); nm.setStyleSheet("font-weight:700; font-size:14.5px;"); st = label("", "sub")
                pb = QProgressBar(); pb.setRange(0, 1000); pb.setTextVisible(False)
                v.addWidget(nm); v.addWidget(st); v.addWidget(pb); cl.addSpacing(10); cl.addLayout(v, 1)
                self.box.insertWidget(0, c); self.rows[j.id] = (c, st, pb)
            c, st, pb = self.rows[j.id]
            pb.setValue(int(j.progress * 1000)); pb.setVisible(j.status == "run")
            st.setText({"wait": t("অপেক্ষায়", "Waiting"), "run": (j.label or t("চলছে…", "Running…")) + f"  {int(j.progress * 100)}%",
                        "done": "✓ " + t("সম্পন্ন", "Done") + (f" · {j.label}" if j.kind == "down" else ""), "fail": "✕ " + j.err}[j.status])
        self.win.update_badge()


class SettingsPage(Page):
    def __init__(self, win):
        super().__init__(win)
        self.header(t("সেটিংস", "Settings"))
        sa = QScrollArea(); sa.setWidgetResizable(True); inner = QWidget(); v = QVBoxLayout(inner); v.setSpacing(14); v.setContentsMargins(0, 0, 8, 0)
        sa.setWidget(inner); self.lay.addWidget(sa, 1)

        def section(title):
            v.addWidget(label(title, "sub")); c = card(); cl = QVBoxLayout(c); cl.setContentsMargins(20, 16, 20, 16); cl.setSpacing(12); v.addWidget(c)
            return cl

        def row(cl, ic, title, sub, widget):
            h = QHBoxLayout(); i = QLabel(); i.setPixmap(icons.tile(ic, C()["ink"], C()["card2"], 40)); h.addWidget(i); h.addSpacing(8)
            tv = QVBoxLayout(); tv.setSpacing(0); tt = label(title); tt.setStyleSheet("font-weight:700; font-size:15px;"); tv.addWidget(tt)
            if sub:
                tv.addWidget(label(sub, "sub"))
            h.addLayout(tv, 1); h.addWidget(widget); cl.addLayout(h)

        s = section(t("ভাষা ও চেহারা", "Language & appearance"))
        lang = QComboBox(); lang.addItems(["বাংলা", "English"]); lang.setCurrentIndex(1 if Prefs.get("lang", "bn") == "en" else 0)
        lang.currentIndexChanged.connect(lambda i: win.set_lang("en" if i else "bn"))
        row(s, "lang", t("ভাষা", "Language"), None, lang)
        th = QComboBox(); th.addItems([t("লাইট", "Light"), t("ডার্ক", "Dark")]); th.setCurrentIndex(1 if Prefs.get("theme", "light") == "dark" else 0)
        th.currentIndexChanged.connect(lambda i: win.set_theme("dark" if i else "light"))
        row(s, "palette", t("থিম", "Theme"), None, th)

        s = section(t("গুছিয়ে রাখা", "Organising"))
        cb = Toggle(); cb.setChecked(Prefs.get("autoSort", True)); cb.toggled.connect(lambda v_: Prefs.put("autoSort", v_))
        row(s, "folder", t("স্বয়ংক্রিয় সাজানো", "Auto organise"), t("আপলোড করা ফাইল ধরন অনুযায়ী ছবি, ভিডিও, ডকুমেন্ট… ফোল্ডারে যাবে", "Uploads go into Photos, Videos, Documents… by type"), cb)
        dl = button(t("বদলান", "Change"), "tonal", None, self.pick_dl)
        self.dl_label = label(win.download_dir(), "sub")
        row(s, "download", t("ডাউনলোড ফোল্ডার", "Download folder"), win.download_dir(), dl)

        s = section(t("ব্যাকআপ", "Backup"))
        cb2 = Toggle(); cb2.setChecked(Prefs.get("auto", False)); cb2.toggled.connect(lambda v_: (Prefs.put("auto", v_), win.backup_timer_reset()))
        row(s, "shield", t("অটো ব্যাকআপ", "Auto backup"), t("বাছাই করা ফোল্ডারের নতুন ফাইল নিজে থেকে ক্লাউডের \"ব্যাকআপ\" ফোল্ডারে যাবে", "New files in chosen folders go to the cloud's \"Backup\" folder by themselves"), cb2)
        self.dirs = QVBoxLayout(); s.addLayout(self.dirs); self.paint_dirs()
        hb = QHBoxLayout(); hb.addWidget(button(t("ফোল্ডার যোগ করুন", "Add folder"), "tonal", "plus", self.add_dir))
        hb.addWidget(button(t("এখনই ব্যাকআপ করুন", "Back up now"), "primary", "upload", win.backup_now)); hb.addStretch(1); s.addLayout(hb)

        s = section(t("এনক্রিপশন", "Encryption"))
        cb3 = Toggle(); cb3.setChecked(Prefs.get("encrypt", False))
        cb3.toggled.connect(lambda v_: self.set_enc(v_, cb3))
        row(s, "lock", t("নতুন আপলোড এনক্রিপ্ট করুন", "Encrypt new uploads"), t("AES-256 · ফোনের অ্যাপের মতো একই ফরম্যাট, একই পাসওয়ার্ডে দুই জায়গায় খোলে", "AES-256 · same format as the phone app, opens on both with the same password"), cb3)
        row(s, "key" if False else "lock", t("এনক্রিপশন পাসওয়ার্ড", "Encryption password"),
            t("পাসওয়ার্ড সেট আছে", "Password is set") if Prefs.get("encPass") else t("সেট করা নেই", "Not set"),
            button(t("পাসওয়ার্ড দিন", "Set password"), "tonal", None, self.set_pass))

        s = section(t("অ্যাকাউন্ট", "Account"))
        me = win.cloud.me
        row(s, "user", (me.first_name if me else "Telegram"), ("+" + me.phone if me and me.phone else ""), button(t("লগআউট", "Log out"), "danger", None, win.logout))
        s = section(t("আপডেট ও তথ্য", "Updates & info"))
        row(s, "update", f"{APP_NAME} {t('ডেস্কটপ', 'Desktop')} {num(VERSION)}", "Developed by Md Sojib Hossain · " + t("ওপেন সোর্স · বিজ্ঞাপন নেই", "Open source · no ads"),
            button(t("আপডেট দেখুন", "Check for update"), "tonal", None, lambda: win.check_update(manual=True)))
        row(s, "code", t("কিবোর্ড শর্টকাট", "Keyboard shortcuts"),
            t("Ctrl+O ফাইল খুলুন · Ctrl+U আপলোড · Ctrl+F খুঁজুন · F5 সিঙ্ক · Delete মুছুন · Ctrl+1…7 পাতা বদল · ভিউয়ারে ← → পরের ফাইল, Space চালু/বন্ধ",
              "Ctrl+O open file · Ctrl+U upload · Ctrl+F search · F5 sync · Delete remove · Ctrl+1…7 switch page · in the viewer ← → next file, Space play/pause"), QLabel())
        v.addStretch(1)

    def pick_dl(self):
        d = QFileDialog.getExistingDirectory(self, t("ডাউনলোড ফোল্ডার", "Download folder"), self.win.download_dir())
        if d:
            Prefs.put("downloadDir", d); self.win.rebuild(5)

    def paint_dirs(self):
        while self.dirs.count():
            it = self.dirs.takeAt(0)
            if it.layout():
                while it.layout().count():
                    w = it.layout().takeAt(0).widget()
                    if w:
                        w.deleteLater()
        for d in Prefs.get("dirs", []):
            h = QHBoxLayout(); l = label("•  " + d); h.addWidget(l, 1)
            x = button(t("সরান", "Remove"), "chip"); x.clicked.connect(lambda _, d=d: self.del_dir(d)); h.addWidget(x)
            self.dirs.addLayout(h)

    def add_dir(self):
        d = QFileDialog.getExistingDirectory(self, t("ব্যাকআপ ফোল্ডার", "Backup folder"), os.path.expanduser("~"))
        if d:
            ds = Prefs.get("dirs", [])
            if d not in ds:
                ds.append(d); Prefs.put("dirs", ds)
            self.paint_dirs()

    def del_dir(self, d):
        Prefs.put("dirs", [x for x in Prefs.get("dirs", []) if x != d]); self.paint_dirs()

    def set_pass(self):
        p = ask(self, t("এনক্রিপশন পাসওয়ার্ড", "Encryption password"),
                t("কমপক্ষে ৬ অক্ষর। ফোনে যে পাসওয়ার্ড দিয়েছেন সেটাই দিন, তাহলে দুই জায়গায় লক করা ফাইল খুলবে।\nভুলে গেলে লক করা ফাইল আর খোলা যাবে না।",
                  "At least 6 characters. Use the same password as on your phone so locked files open on both.\nIf you forget it, locked files can't be opened."), "", True)
        if p is None:
            return
        if len(p) < 6:
            toast(self.win, t("কমপক্ষে ৬ অক্ষর দিন", "Enter at least 6 characters")); return
        Prefs.put("encPass", p); toast(self.win, t("পাসওয়ার্ড সেট হয়েছে", "Password set")); self.win.rebuild(5)

    def set_enc(self, v_, cb):
        if v_ and not Prefs.get("encPass"):
            cb.setChecked(False); toast(self.win, t("আগে একটি পাসওয়ার্ড দিন", "Set a password first")); return
        Prefs.put("encrypt", v_)


def open_local_viewer(parent, path, files=None):
    """Opens a file from this computer; ← → walks through the other files in its folder."""
    path = os.path.abspath(path)
    if files is None:
        d = os.path.dirname(path)
        try:
            files = sorted((os.path.join(d, n) for n in os.listdir(d) if not n.startswith(".") and os.path.isfile(os.path.join(d, n))), key=lambda x: x.lower())
        except OSError:
            files = [path]
    if path not in files:
        files = [path] + files
    items = [{"name": os.path.basename(x), "path": x} for x in files]
    v = Viewer(parent, path, os.path.basename(path), C(), items, files.index(path))
    v.setAttribute(Qt.WA_DeleteOnClose); v.setWindowIcon(QIcon(icons.emblem(256))); v.show()
    return v


GH_USER = updater.OWNER
GH_PROFILE = f"https://github.com/{GH_USER}"
GH_REPO = f"https://github.com/{GH_USER}/{updater.REPO}"


class DevPage(Page):
    """About the developer, the project links and the update check."""

    def __init__(self, win):
        super().__init__(win)
        self.header(t("ডেভেলপার", "Developer"), t("যিনি মেঘঘর বানিয়েছেন", "The person who made Meghghor"))
        sa = QScrollArea(); sa.setWidgetResizable(True); inner = QWidget(); v = QVBoxLayout(inner); v.setSpacing(14); v.setContentsMargins(0, 0, 8, 0)
        sa.setWidget(inner); self.lay.addWidget(sa, 1)
        # profile hero
        hero = card("hero"); hl = QHBoxLayout(hero); hl.setContentsMargins(28, 26, 28, 26); hl.setSpacing(22)
        av = QLabel(); av.setPixmap(avatar("SH", 108)); hl.addWidget(av, 0, Qt.AlignTop)
        tv = QVBoxLayout(); tv.setSpacing(4)
        nm = label("Md Sojib Hossain"); nm.setStyleSheet("font-size: 27px; font-weight: 700; color: white;"); tv.addWidget(nm)
        tv.addWidget(label(t("মোঃ সজীব হোসেন · অ্যাপ ডেভেলপার", "মোঃ সজীব হোসেন · App developer"), "heroSub"))
        bio = label(t("বাংলাদেশি, প্রবাসে কাজের পাশাপাশি বাংলা ভাষাভাষীদের জন্য সহজ, বিজ্ঞাপনমুক্ত, ওপেন সোর্স অ্যাপ বানাই। মেঘঘর তার একটি: আপনার নিজের Telegram-এ আনলিমিটেড, প্রাইভেট ক্লাউড।",
                      "Bangladeshi. Alongside work abroad, I build simple, ad-free, open-source apps for Bangla speakers. Meghghor is one: unlimited, private cloud in your own Telegram."), "heroSub", True)
        bio.setStyleSheet("color: rgba(255,255,255,0.82); font-size: 14px;"); tv.addSpacing(6); tv.addWidget(bio)
        br = QHBoxLayout(); br.setSpacing(10)
        br.addWidget(button("  GitHub", "white", "github", lambda: QDesktopServices.openUrl(QUrl(GH_PROFILE))))
        br.addWidget(button("  " + t("সোর্স কোড", "Source code"), "ghost", "code", lambda: QDesktopServices.openUrl(QUrl(GH_REPO))))
        br.addStretch(1); tv.addSpacing(10); tv.addLayout(br)
        hl.addLayout(tv, 1); v.addWidget(hero)

        # update card
        up = card(); ul = QVBoxLayout(up); ul.setContentsMargins(22, 18, 22, 18); ul.setSpacing(10)
        uh = QHBoxLayout(); ic = QLabel(); ic.setPixmap(icons.tile("update", C()["ink"], C()["card2"], 44)); uh.addWidget(ic); uh.addSpacing(8)
        utv = QVBoxLayout(); utv.setSpacing(0); utv.addWidget(label(t("সফটওয়্যার আপডেট", "Software update"), "h2"))
        self.ustat = label(t("আপনার সংস্করণ ", "Your version ") + num(VERSION), "sub"); utv.addWidget(self.ustat)
        uh.addLayout(utv, 1)
        self.ubtn = button(t("আপডেট দেখুন", "Check for update"), "primary", "update", lambda: win.check_update(manual=True)); uh.addWidget(self.ubtn)
        ul.addLayout(uh)
        ar = QHBoxLayout(); ar.addWidget(label(t("চালু হলে নিজে থেকে দিনে একবার নতুন সংস্করণ খুঁজবে", "Look for a new version once a day on start"), "sub"), 1)
        tg = Toggle(); tg.setChecked(Prefs.get("autoUpdate", True)); tg.toggled.connect(lambda x: Prefs.put("autoUpdate", x)); ar.addWidget(tg)
        ul.addLayout(ar); v.addWidget(up)

        # links
        lk = card(); ll = QGridLayout(lk); ll.setContentsMargins(18, 16, 18, 16); ll.setHorizontalSpacing(12); ll.setVerticalSpacing(12)
        links = [("github", t("GitHub প্রোফাইল", "GitHub profile"), "github.com/" + GH_USER, GH_PROFILE),
                 ("code", t("সোর্স কোড", "Source code"), f"{GH_USER}/{updater.REPO}", GH_REPO),
                 ("download", t("সব রিলিজ", "All releases"), t("APK ও .deb ডাউনলোড", "APK & .deb downloads"), updater.PAGE),
                 ("bug", t("সমস্যা জানান", "Report a problem"), t("GitHub Issues-এ লিখুন", "Write on GitHub Issues"), GH_REPO + "/issues/new")]
        for i, (ic_, a, b, url) in enumerate(links):
            c = QFrame(); c.setObjectName("linkcard"); c.setCursor(Qt.PointingHandCursor)
            c.setStyleSheet(f"#linkcard {{ background: {C()['card2']}; border-radius: 18px; }} #linkcard:hover {{ background: {C()['sel']}; }}")
            h = QHBoxLayout(c); h.setContentsMargins(14, 12, 14, 12)
            il = QLabel(); il.setPixmap(icons.tile(ic_, C()["ink"], C()["card"], 40)); h.addWidget(il); h.addSpacing(6)
            vv = QVBoxLayout(); vv.setSpacing(0); x = label(a); x.setStyleSheet("font-weight: 700; font-size: 14.5px;"); vv.addWidget(x); vv.addWidget(label(b, "sub"))
            h.addLayout(vv, 1); ar_ = QLabel(); ar_.setPixmap(icons.icon("next", C()["sub"]).pixmap(18, 18)); h.addWidget(ar_)
            c.mousePressEvent = lambda e, url=url: QDesktopServices.openUrl(QUrl(url))
            ll.addWidget(c, i // 2, i % 2)
        v.addWidget(lk)

        # about the app
        ab = card(); al = QVBoxLayout(ab); al.setContentsMargins(22, 18, 22, 18); al.setSpacing(8)
        al.addWidget(label(t("অ্যাপ সম্পর্কে", "About the app"), "h2"))
        for line in (t("মেঘঘর ডেস্কটপ ", "Meghghor Desktop ") + num(VERSION) + " · Linux (Deepin, UOS, Ubuntu, Debian)",
                     t("আপনার ফাইল শুধু আপনার নিজের Telegram চ্যানেলে থাকে। কোনো সার্ভার নেই, কোনো বিজ্ঞাপন নেই, কোনো ট্র্যাকিং নেই।",
                       "Your files live only in your own Telegram channel. No server, no ads, no tracking."),
                     t("ফোনের মেঘঘর অ্যাপের সাথে একই ক্লাউড ও একই এনক্রিপশন।", "Same cloud and same encryption as the Meghghor phone app."),
                     t("তৈরি: Python, Qt, Telethon · লাইসেন্স: MIT (ওপেন সোর্স)", "Built with Python, Qt, Telethon · License: MIT (open source)")):
            al.addWidget(label("•  " + line, "sub", True))
        v.addWidget(ab)
        cr = label(t("ভালোবাসা দিয়ে বানানো, বাংলাদেশ থেকে ♥", "Made with love, from Bangladesh ♥"), "sub"); cr.setAlignment(Qt.AlignCenter); v.addWidget(cr)
        v.addStretch(1)

    def refresh(self):
        r = getattr(self.win, "release", None)
        if r and updater.newer(r.tag):
            self.ustat.setText(t("নতুন সংস্করণ ", "New version ") + num(r.version) + t(" এসেছে · আপনার ", " is out · yours ") + num(VERSION))
            self.ubtn.setText(t("এখনই আপডেট", "Update now"))


def avatar(text, s):
    pm = QPixmap(s, s); pm.fill(Qt.transparent); p = QPainter(pm); p.setRenderHint(QPainter.Antialiasing)
    from PyQt5.QtGui import QLinearGradient, QBrush, QPen
    g = QLinearGradient(0, 0, s, s); g.setColorAt(0, QColor("#FFFFFF")); g.setColorAt(1, QColor("#C9CDD6"))
    p.setPen(Qt.NoPen); p.setBrush(QBrush(g)); p.drawEllipse(0, 0, s, s)
    f = QFont("Hind Siliguri"); f.setPixelSize(int(s * 0.36)); f.setBold(True); p.setFont(f); p.setPen(QColor("#111318"))
    p.drawText(pm.rect(), Qt.AlignCenter, text); p.end()
    return pm


class UpdateDialog(QDialog):
    def __init__(self, win, rel):
        super().__init__(win); self.win = win; self.rel = rel
        self.setWindowTitle(t("নতুন সংস্করণ", "New version")); self.setMinimumWidth(520)
        v = QVBoxLayout(self); v.setContentsMargins(26, 24, 26, 22); v.setSpacing(12)
        h = QHBoxLayout(); lg = QLabel(); lg.setPixmap(icons.emblem(56)); h.addWidget(lg); h.addSpacing(10)
        tv = QVBoxLayout(); tv.setSpacing(0)
        tv.addWidget(label(t("মেঘঘর ", "Meghghor ") + num(rel.version) + t(" এসেছে", " is available"), "h2"))
        tv.addWidget(label(t("আপনার সংস্করণ ", "You have ") + num(VERSION) + (f" · {size(rel.size)}" if rel.size else ""), "sub"))
        h.addLayout(tv, 1); v.addLayout(h)
        if rel.notes:
            nb = QTextBrowser(); nb.setMarkdown(rel.notes); nb.setMaximumHeight(220); nb.setOpenExternalLinks(True)
            nb.setStyleSheet(f"background: {C()['card2']}; border: none; border-radius: 14px; padding: 10px; font-size: 13.5px;")
            v.addWidget(nb)
        self.bar = QProgressBar(); self.bar.setRange(0, 1000); self.bar.setTextVisible(False); self.bar.hide(); v.addWidget(self.bar)
        self.msg = label("", "sub", True); self.msg.hide(); v.addWidget(self.msg)
        b = QHBoxLayout(); b.addStretch(1)
        self.later = button(t("পরে", "Later"), "tonal", None, self.reject); b.addWidget(self.later)
        self.go = button(t("এখনই আপডেট", "Update now"), "primary", "download", self.start); b.addWidget(self.go)
        v.addLayout(b)

    def start(self):
        self.go.setEnabled(False); self.bar.show(); self.msg.show(); self.msg.setText(t("ডাউনলোড হচ্ছে…", "Downloading…"))
        br = self.win.bridge

        def work():
            try:
                deb = updater.download(self.rel, lambda d, tot: tot and br.call(lambda: self.bar.setValue(int(1000 * d / tot))))
                br.call(lambda: (self.msg.setText(t("ইনস্টল হচ্ছে… সিস্টেম পাসওয়ার্ড চাইলে দিন।", "Installing… enter your system password if asked.")), self.bar.setRange(0, 0)))
                r = updater.install(deb)
                br.call(lambda: self.done_ok(r))
            except PermissionError:
                br.call(lambda: self.fail(t("ইনস্টল বাতিল হয়েছে।", "Install was cancelled.")))
            except Exception as e:
                br.call(lambda e=e: self.fail(str(e) or type(e).__name__))
        threading.Thread(target=work, daemon=True).start()

    def done_ok(self, r):
        self.bar.setRange(0, 1000); self.bar.setValue(1000)
        if r == "installed":
            self.msg.setText(t("আপডেট হয়েছে ✓ নতুন সংস্করণ চালু করতে আবার খুলুন।", "Updated ✓ Restart to use the new version."))
            self.go.setText(t("আবার চালু করুন", "Restart")); self.go.setEnabled(True)
            self.go.clicked.disconnect(); self.go.clicked.connect(lambda: (updater.restart(), QApplication.quit()))
        else:
            self.msg.setText(t("প্যাকেজ ইনস্টলার খুলেছে। সেখানে Install চাপুন, তারপর মেঘঘর আবার খুলুন।", "The package installer opened. Press Install there, then reopen Meghghor."))
            self.later.setText(t("ঠিক আছে", "OK"))

    def fail(self, e):
        self.bar.hide(); self.go.setEnabled(True); self.go.setText(t("আবার চেষ্টা", "Try again"))
        self.msg.setText("✕ " + e + "\n" + t("রিলিজ পেজ থেকে .deb নামিয়েও ইনস্টল করতে পারেন।", "You can also download the .deb from the releases page."))


# ---------------------------------------------------------------- main window
class Main(QMainWindow):
    NAV = [("home", "হোম", "Home"), ("cloud", "ক্লাউড", "Cloud"), ("image", "ছবি ও ভিডিও", "Photos"), ("trash", "রিসাইকেল বিন", "Recycle bin"),
           ("transfer", "ট্রান্সফার", "Transfers"), ("gear", "সেটিংস", "Settings"), ("user", "ডেভেলপার", "Developer")]

    def __init__(self, cloud=None):
        super().__init__()
        self.bridge = Bridge()
        self.cloud = cloud or Cloud(self.bridge)
        if cloud:
            cloud.bridge = self.bridge
        self.setWindowTitle(APP_NAME); self.setWindowIcon(QIcon(icons.emblem(256)))
        self.resize(1180, 760); self.setMinimumSize(920, 620)
        g = Prefs.get("geom")
        if g:
            from PyQt5.QtCore import QByteArray
            self.restoreGeometry(QByteArray.fromHex(g.encode()))
        self.release = None; self.tray = None; self.quitting = False
        for keys, fn in (("Ctrl+O", lambda: self.open_local()), ("Ctrl+U", lambda: hasattr(self, "stack") and self.pick_upload()),
                         ("Ctrl+F", self.focus_search), ("F5", lambda: hasattr(self, "stack") and self.sync()),
                         ("Delete", self.delete_selected), ("Ctrl+Q", self.quit_app)):
            QShortcut(QKeySequence(keys), self, fn)
        for i in range(7):
            QShortcut(QKeySequence(f"Ctrl+{i + 1}"), self, lambda i=i: hasattr(self, "stack") and self.nav_to(i))
        self.bridge.jobs.connect(self.jobs_tick); self._was_active = 0
        if updater.due():
            QTimer.singleShot(6000, lambda: self.check_update(False))
        self.bridge.cloud.connect(self.refresh_current)
        self.backup = QTimer(self); self.backup.timeout.connect(self.backup_now)
        self.loading(t("Telegram-এর সাথে যুক্ত হচ্ছে…", "Connecting to Telegram…"))
        self.cloud.run(self.cloud.connect(), self.on_connect)

    # ------------------------------------------------ auth screens
    def auth_page(self, title, sub=None):
        w = QWidget(); w.setObjectName("root"); outer = QVBoxLayout(w); outer.setAlignment(Qt.AlignCenter)
        lg = QLabel(); lg.setPixmap(icons.emblem(92)); lg.setAlignment(Qt.AlignCenter); outer.addWidget(lg)
        nm = label(t("মেঘঘর", "Meghghor"), "title"); nm.setAlignment(Qt.AlignCenter); outer.addWidget(nm)
        tg = label(t("আপনার Telegram-এ আনলিমিটেড ক্লাউড", "Unlimited cloud in your Telegram"), "sub"); tg.setAlignment(Qt.AlignCenter); outer.addWidget(tg)
        outer.addSpacing(18)
        c = card(); c.setFixedWidth(460); c.setStyleSheet(f"#card {{ border: 1px solid {C()['line']}; }}"); cl = QVBoxLayout(c); cl.setContentsMargins(28, 26, 28, 26); cl.setSpacing(12)
        cl.addWidget(label(title, "h2"))
        if sub:
            cl.addWidget(label(sub, "sub", True))
        outer.addWidget(c, 0, Qt.AlignHCenter)
        cred = label("Developed by Md Sojib Hossain", "sub"); cred.setAlignment(Qt.AlignCenter); outer.addSpacing(18); outer.addWidget(cred)
        self.setCentralWidget(w)
        return cl

    def loading(self, msg):
        cl = self.auth_page(msg); pb = QProgressBar(); pb.setRange(0, 0); cl.addWidget(pb)

    def on_connect(self, r, e):
        if e:
            cl = self.auth_page(t("যুক্ত হওয়া যায়নি", "Couldn't connect"), e)
            cl.addWidget(button(t("আবার চেষ্টা", "Retry"), "primary", "sync", lambda: (self.loading(t("Telegram-এর সাথে যুক্ত হচ্ছে…", "Connecting to Telegram…")), self.cloud.run(self.cloud.connect(), self.on_connect))))
            cl.addWidget(button(t("API কী বদলান", "Change API keys"), "tonal", None, self.show_keys))
            return
        {"keys": self.show_keys, "phone": self.show_phone, "ready": self.show_main}[r]()

    def show_keys(self):
        cl = self.auth_page(t("প্রথমবার সেটআপ", "First-time setup"),
                            t("Telegram-এর সাথে যুক্ত হতে একবার API ID ও API Hash লাগবে। my.telegram.org-এ লগইন করে \"API development tools\" থেকে এগুলো পাবেন (ফ্রি, ১ মিনিট)। ফোনের অ্যাপে যেটা দিয়েছেন সেটাই দিতে পারেন।",
                              "You need an API ID and API Hash once. Log in at my.telegram.org and open \"API development tools\" (free, 1 minute). You can reuse the ones from the phone app."))
        i = QLineEdit(); i.setPlaceholderText(t("API ID (যেমন 1234567)", "API ID (e.g. 1234567)")); cl.addWidget(i)
        h = QLineEdit(); h.setPlaceholderText("API Hash"); cl.addWidget(h)
        cl.addWidget(button(t("my.telegram.org খুলুন", "Open my.telegram.org"), "tonal", "next", lambda: QDesktopServices.openUrl(QUrl("https://my.telegram.org/apps"))))

        def go():
            a, b = i.text().strip(), h.text().strip()
            if not a.isdigit() or len(b) < 20:
                toast(self, t("সঠিক API ID ও Hash দিন", "Enter a valid API ID and Hash")); return
            Prefs.put("apiId", int(a)); Prefs.put("apiHash", b); self.cloud.client = None
            self.loading(t("Telegram-এর সাথে যুক্ত হচ্ছে…", "Connecting to Telegram…")); self.cloud.run(self.cloud.connect(), self.on_connect)
        cl.addWidget(button(t("সংরক্ষণ করে এগিয়ে যান", "Save and continue"), "primary", "check", go))

    def show_phone(self):
        cl = self.auth_page(t("Telegram দিয়ে লগইন", "Log in with Telegram"),
                            t("দেশের কোডসহ আপনার Telegram নম্বর দিন। কোডটি আপনার Telegram অ্যাপে যাবে।", "Enter your Telegram number with country code. The code arrives in your Telegram app."))
        ph = QLineEdit(); ph.setPlaceholderText("+880 1xxx xxxxxx")
        cr = QHBoxLayout(); cr.setSpacing(6)
        for k in ("+880", "+974", "+966", "+971", "+968"):
            b = button(k, "chip"); b.clicked.connect(lambda _, k=k: (ph.setText(k + " "), ph.setFocus())); cr.addWidget(b)
        cr.addStretch(1); cl.addLayout(cr); cl.addWidget(ph)

        def go():
            n = "".join(ch for ch in ph.text() if ch.isdigit() or ch == "+")
            if len(n) < 8:
                toast(self, t("সঠিক নম্বর দিন", "Enter a valid number")); return
            self.loading(t("কোড পাঠানো হচ্ছে…", "Sending code…"))
            self.cloud.run(self.cloud.send_code(n), lambda r, e: self.show_code(r) if not e else (self.show_phone(), toast(self, e)))
        ph.returnPressed.connect(go)
        cl.addWidget(button(t("কোড পাঠান", "Send code"), "primary", "next", go))
        cl.addWidget(button(t("API কী বদলান", "Change API keys"), "tonal", None, self.show_keys))
        ph.setFocus()

    def show_code(self, typ):
        where = t("SMS-এ", "by SMS") if "Sms" in (typ or "") else t("আপনার Telegram অ্যাপে", "in your Telegram app")
        cl = self.auth_page(t("কোড দিন", "Enter code"), t(f"{where} একটি কোড পাঠানো হয়েছে।", f"A code was sent {where}."))
        c = QLineEdit(); c.setPlaceholderText(t("কোড", "Code")); c.setAlignment(Qt.AlignCenter); c.setStyleSheet("font-size: 22px; letter-spacing: 6px;"); cl.addWidget(c)

        def go():
            k = c.text().strip()
            if len(k) < 4:
                return
            self.loading(t("যাচাই হচ্ছে…", "Verifying…"))
            self.cloud.run(self.cloud.sign_in(k), lambda r, e: (self.show_code(typ), toast(self, e)) if e else self.show_password() if r == "password" else self.show_main())
        c.returnPressed.connect(go)
        cl.addWidget(button(t("লগইন", "Log in"), "primary", "check", go))
        cl.addWidget(button(t("অন্য নম্বর", "Other number"), "tonal", "back", self.show_phone))
        c.setFocus()

    def show_password(self):
        cl = self.auth_page(t("টু-স্টেপ পাসওয়ার্ড", "Two-step password"), t("আপনার Telegram-এ টু-স্টেপ ভেরিফিকেশন চালু আছে।", "Two-step verification is on for your Telegram."))
        p = QLineEdit(); p.setEchoMode(QLineEdit.Password); p.setPlaceholderText(t("পাসওয়ার্ড", "Password")); cl.addWidget(p)

        def go():
            self.loading(t("যাচাই হচ্ছে…", "Verifying…"))
            self.cloud.run(self.cloud.check_password(p.text()), lambda r, e: (self.show_password(), toast(self, e)) if e else self.show_main())
        p.returnPressed.connect(go)
        cl.addWidget(button(t("লগইন", "Log in"), "primary", "lock", go)); p.setFocus()

    # ------------------------------------------------ main layout
    def show_main(self, page=0):
        root = QWidget(); root.setObjectName("root"); h = QHBoxLayout(root); h.setContentsMargins(0, 0, 0, 0); h.setSpacing(0)
        side = QFrame(); side.setObjectName("side"); side.setFixedWidth(250); sv = QVBoxLayout(side); sv.setContentsMargins(18, 24, 18, 18); sv.setSpacing(6)
        lh = QHBoxLayout(); lg = QLabel(); lg.setPixmap(icons.emblem(44)); lh.addWidget(lg); lh.addSpacing(8)
        tl = QVBoxLayout(); tl.setSpacing(0); n = label(t("মেঘঘর", "Meghghor")); n.setStyleSheet("font-size: 21px; font-weight: 700;"); tl.addWidget(n)
        tl.addWidget(label(t("ডেস্কটপ", "Desktop"), "sub")); lh.addLayout(tl); lh.addStretch(1); sv.addLayout(lh); sv.addSpacing(18)
        self.navs = []
        for i, (ic, bn, en_) in enumerate(self.NAV):
            b = QPushButton("   " + t(bn, en_)); b.setObjectName("nav"); b.setCheckable(True); b.setCursor(Qt.PointingHandCursor)
            b.setIcon(icons.icon(ic, C()["ink"])); b.setIconSize(QSize(22, 22)); b.clicked.connect(lambda _, i=i: self.nav_to(i))
            sv.addWidget(b); self.navs.append(b)
        sv.addStretch(1)
        acc = card(); acc.setStyleSheet(f"#card {{ background: {C()['card2']}; border-radius: 20px; }}"); al = QVBoxLayout(acc); al.setContentsMargins(14, 12, 14, 12)
        me = self.cloud.me
        al.addWidget(label(("● " + (me.first_name or "Telegram")) if me else "● Telegram"))
        self.used = label("", "sub"); al.addWidget(self.used)
        sv.addWidget(acc)
        cr = label("Developed by\nMd Sojib Hossain", "sub"); cr.setStyleSheet("font-size: 11.5px;"); sv.addWidget(cr)
        h.addWidget(side)
        self.stack = QStackedWidget(); h.addWidget(self.stack, 1)
        self.pages = [HomePage(self), CloudPage(self), PhotosPage(self), BinPage(self), TransfersPage(self), SettingsPage(self), DevPage(self)]
        self.home, self.cloud_page = self.pages[0], self.pages[1]
        for p in self.pages:
            self.stack.addWidget(p)
        self.setCentralWidget(root)
        self.nav_to(page)
        if not Prefs.get("lastSync") and self.cloud.client:
            self.sync()
        self.backup_timer_reset()

    def nav_to(self, i):
        for k, b in enumerate(self.navs):
            b.setChecked(k == i)
            b.setIcon(icons.icon(self.NAV[k][0], C()["on"] if k == i else C()["ink"]))
        self.stack.setCurrentIndex(i)
        self.pages[i].refresh()
        n, s = self.cloud.db.stats(); self.used.setText(f"{num(n)} {t('টি ফাইল', 'files')} · {size(s)}")

    def refresh_current(self):
        if hasattr(self, "stack"):
            self.pages[self.stack.currentIndex()].refresh()
            n, s = self.cloud.db.stats(); self.used.setText(f"{num(n)} {t('টি ফাইল', 'files')} · {size(s)}")

    # ------------------------------------------------ desktop niceties
    def focus_search(self):
        if hasattr(self, "stack"):
            self.nav_to(1); self.cloud_page.search.setFocus(); self.cloud_page.search.selectAll()

    def delete_selected(self):
        if not hasattr(self, "stack"):
            return
        page = self.pages[self.stack.currentIndex()]
        lst = getattr(page, "list", None) or getattr(page, "recent", None)
        if lst is None:
            return
        files = [v for typ, v in lst.selected() if typ == "file"]
        if files:
            (self.purge if lst.trash else self.trash)(files)

    def ensure_tray(self):
        if self.tray or not QSystemTrayIcon.isSystemTrayAvailable():
            return
        self.tray = QSystemTrayIcon(QIcon(icons.emblem(64)), self); self.tray.setToolTip(APP_NAME)
        m = QMenu()
        m.addAction(t("মেঘঘর খুলুন", "Open Meghghor"), self.bring_up)
        m.addAction(t("এখনই ব্যাকআপ", "Back up now"), lambda: hasattr(self, "stack") and self.backup_now())
        m.addSeparator(); m.addAction(t("বন্ধ করুন", "Quit"), self.quit_app)
        self.tray.setContextMenu(m); self.tray.activated.connect(lambda r: r == QSystemTrayIcon.Trigger and self.bring_up())
        self.tray.show()

    def bring_up(self):
        self.showNormal(); self.raise_(); self.activateWindow()

    def quit_app(self):
        self.quitting = True; self.close(); QApplication.quit()

    def closeEvent(self, e):
        Prefs.put("geom", bytes(self.saveGeometry().toHex()).decode())
        busy = any(j.status in ("wait", "run") for j in self.cloud.jobs)
        if not self.quitting and (Prefs.get("auto", False) or busy) and QSystemTrayIcon.isSystemTrayAvailable():
            self.ensure_tray(); self.hide(); e.ignore()
            if not Prefs.get("trayHint"):
                Prefs.put("trayHint", True)
                self.tray.showMessage(APP_NAME, t("মেঘঘর পেছনে চলছে, আপলোড ও ব্যাকআপ চলবে। বন্ধ করতে ট্রে আইকনে ডান-ক্লিক করুন।",
                                                  "Meghghor keeps running for uploads and backup. Right-click the tray icon to quit."), QSystemTrayIcon.Information, 5000)
            return
        e.accept()

    def jobs_tick(self):
        active = sum(1 for j in self.cloud.jobs if j.status in ("wait", "run"))
        if self._was_active and not active:
            ok = sum(1 for j in self.cloud.jobs if j.status == "done"); bad = sum(1 for j in self.cloud.jobs if j.status == "fail")
            msg = num(ok) + t("টি কাজ সম্পন্ন", " tasks done") + (f" · {num(bad)} " + t("টি ব্যর্থ", "failed") if bad else "")
            if self.tray:
                self.tray.showMessage(APP_NAME, msg, QSystemTrayIcon.Information, 4000)
            elif not self.isActiveWindow():
                QApplication.alert(self)
        self._was_active = active

    # ------------------------------------------------ updates
    def check_update(self, manual=False):
        if manual:
            toast(self, t("নতুন সংস্করণ খোঁজা হচ্ছে…", "Looking for a new version…"))

        def work():
            try:
                r, err = updater.latest(), None
            except Exception as e:
                r, err = None, str(e)
            self.bridge.call(lambda: self.update_result(r, err, manual))
        threading.Thread(target=work, daemon=True).start()

    def update_result(self, rel, err, manual):
        if err:
            if manual:
                toast(self, t("আপডেট দেখা যায়নি। ইন্টারনেট দেখুন।", "Couldn't check. Check the internet."))
            return
        self.release = rel
        if rel and updater.newer(rel.tag):
            if hasattr(self, "stack"):
                self.navs[6].setText("   " + t("ডেভেলপার", "Developer") + "  •")
                self.pages[6].refresh()
            if manual or Prefs.get("skipVer") != rel.tag:
                d = UpdateDialog(self, rel)
                if d.exec_() != QDialog.Accepted and not manual:
                    Prefs.put("skipVer", rel.tag)
        elif manual:
            toast(self, t("আপনি সর্বশেষ সংস্করণ ব্যবহার করছেন ✓", "You're on the latest version ✓"))

    def update_badge(self):
        if not hasattr(self, "navs"):
            return
        active = sum(1 for j in self.cloud.jobs if j.status in ("wait", "run"))
        self.navs[4].setText("   " + t("ট্রান্সফার", "Transfers") + (f"  ({num(active)})" if active else ""))

    def rebuild(self, page=None):
        cur = self.stack.currentIndex() if page is None and hasattr(self, "stack") else (page or 0)
        QApplication.instance().setStyleSheet(qss())
        self.show_main(cur)

    def set_lang(self, l):
        Prefs.put("lang", l); self.rebuild(5)

    def set_theme(self, th):
        Prefs.put("theme", th); self.rebuild(5)

    def show_filter(self, k):
        self.nav_to(1); self.cloud_page.set_filter(k)

    # ------------------------------------------------ actions
    def download_dir(self):
        return Prefs.get("downloadDir") or os.path.join(os.path.expanduser("~"), t("ডাউনলোড", "Downloads") if os.path.isdir(os.path.expanduser("~/ডাউনলোড")) else "Downloads", "Meghghor")

    def sync(self):
        toast(self, t("ক্লাউড সিঙ্ক হচ্ছে…", "Syncing cloud…"))
        self.cloud.run(self.cloud.sync(), lambda r, e: (toast(self, e if e else t("সিঙ্ক সম্পন্ন · ", "Sync done · ") + num(r) + t("টি ফাইল", " files")), self.refresh_current()))

    def pick_upload(self):
        fs, _ = QFileDialog.getOpenFileNames(self, t("ফাইল আপলোড", "Upload files"), os.path.expanduser("~"))
        if fs:
            self.upload_paths(fs, self.cloud_page.path if self.stack.currentIndex() == 1 else "/")

    def pick_folder_upload(self):
        d = QFileDialog.getExistingDirectory(self, t("ফোল্ডার আপলোড", "Upload folder"), os.path.expanduser("~"))
        if d:
            self.upload_paths([d], "/")

    def upload_paths(self, paths, folder):
        n = 0
        for p in paths:
            if os.path.isdir(p):
                base = os.path.basename(p.rstrip("/"))
                for r, _, fs in os.walk(p):
                    rel = os.path.relpath(r, p)
                    tgt = (folder.rstrip("/") + "/" + base + ("" if rel == "." else "/" + rel)).replace("//", "/")
                    for f in fs:
                        if not f.startswith("."):
                            self.cloud.add(Job("up", f, os.path.join(r, f), tgt)); n += 1
            elif os.path.isfile(p):
                self.cloud.add(Job("up", os.path.basename(p), p, folder)); n += 1
        toast(self, num(n) + t("টি ফাইল আপলোড তালিকায়", " files added to uploads"))

    def backup_timer_reset(self):
        self.backup.stop()
        if Prefs.get("auto", False):
            self.backup.start(30 * 60 * 1000)
            QTimer.singleShot(5000, lambda: self.backup_now(quiet=True))

    def backup_now(self, quiet=False):
        n = 0
        queued = {j.path for j in self.cloud.jobs if j.status in ("wait", "run")}
        for d in Prefs.get("dirs", []):
            base = os.path.basename(d.rstrip("/"))
            for r, _, fs in os.walk(d):
                for f in fs:
                    if f.startswith("."):
                        continue
                    p = os.path.join(r, f)
                    try:
                        st = os.stat(p)
                    except OSError:
                        continue
                    if p in queued or self.cloud.db.backed(p, st.st_size, int(st.st_mtime * 1000)):
                        continue
                    self.cloud.add(Job("up", f, p, "/ব্যাকআপ/" + base, auto=True)); n += 1
        if not quiet or n:
            toast(self, (num(n) + t("টি নতুন ফাইল আপলোড হচ্ছে", " new files uploading")) if n else t("সব কিছু আগেই ব্যাকআপ হয়ে আছে ✓", "Everything is already backed up ✓"))

    def cached(self, f):
        return os.path.join(CACHE_DIR, "open", f["grp"], f["name"])

    def fetch_cached(self, f, prog, done):
        dest = self.cached(f)
        if os.path.exists(dest) and os.path.getsize(dest) > 0:
            done(dest, None); return

        def pr(i, n):
            def cb(d, tot):
                if tot:
                    self.bridge.call(lambda: prog((i + d / tot) / n))
            return cb
        self.cloud.run(self.cloud.fetch(f, dest + ".part", pr), lambda r, e: done(None, e) if e else (os.replace(dest + ".part", dest), done(dest, None)))

    def open_file(self, f, siblings=None):
        """Opens a cloud file in the built-in viewer; ← → walks through the other files in the same view."""
        items = siblings or [f]
        idx = next((i for i, x in enumerate(items) if x["grp"] == f["grp"]), 0)

        def fetch(it, viewer, i):
            self.fetch_cached(it, lambda p: viewer.isVisible() and viewer.index == i and viewer.set_loading(it["name"], p, t("ক্লাউড থেকে আনা হচ্ছে…", "Fetching from the cloud…")),
                              lambda path, err: viewer.fetched(i, path, err))
        dest = self.cached(f)
        ready = os.path.exists(dest) and os.path.getsize(dest) > 0
        v = Viewer(self, dest if ready else None, f["name"], C(), items, idx, fetch, lambda it: self.download([it]))
        v.setAttribute(Qt.WA_DeleteOnClose); v.show()

    def open_external(self, f):
        toast(self, t("খোলা হচ্ছে…", "Opening…"))
        self.fetch_cached(f, lambda p: None, lambda path, e: toast(self, e) if e else open_path(path))

    def open_local(self):
        fs, _ = QFileDialog.getOpenFileNames(self, t("কম্পিউটারের ফাইল খুলুন", "Open a file from this computer"), os.path.expanduser("~"))
        if fs:
            open_local_viewer(self, fs[0], fs if len(fs) > 1 else None)

    def download(self, files):
        d = self.download_dir(); os.makedirs(d, exist_ok=True)
        for f in files:
            dest = os.path.join(d, f["name"]); base, ext = os.path.splitext(dest); i = 1
            while os.path.exists(dest):
                dest = f"{base} ({i}){ext}"; i += 1
            self.cloud.add(Job("down", f["name"], f=f, dest=dest))
        toast(self, num(len(files)) + t("টি ফাইল ডাউনলোড হবে", " files will download"))

    def done_toast(self, ok):
        return lambda r, e: (toast(self, e) if e else toast(self, ok), self.refresh_current())

    def rename(self, item):
        typ, v = item
        if typ == "folder":
            toast(self, t("ফোল্ডারের নাম ফোনের অ্যাপ থেকে বদলান", "Rename folders from the phone app")); return
        n = ask(self, t("নাম বদলান", "Rename"), t("নতুন নাম", "New name"), v["name"])
        if n and n != v["name"]:
            v["name"] = n; self.cloud.run(self.cloud.save_meta(v), self.done_toast(t("নাম বদলানো হয়েছে", "Renamed")))

    def move(self, files):
        folders = sorted({r["folder"] for r in self.cloud.db.q("SELECT DISTINCT folder FROM files WHERE folder NOT LIKE '/.trash%'")} |
                         {r["path"] for r in self.cloud.db.q("SELECT path FROM folders")} | {"/"})
        d = QInputDialog(self); d.setWindowTitle(t("অন্য ফোল্ডারে সরান", "Move to folder")); d.setLabelText(t("ফোল্ডার বাছুন বা নতুন পথ লিখুন", "Pick a folder or type a new path"))
        d.setComboBoxItems(folders); d.setComboBoxEditable(True); d.setOkButtonText(t("সরান", "Move")); d.setCancelButtonText(t("বাতিল", "Cancel"))
        if not d.exec_():
            return
        p = "/" + d.textValue().strip().strip("/")
        p = "/" if p == "/" else p

        async def go():
            for f in files:
                f["folder"] = p; await self.cloud.save_meta(f)
        self.cloud.run(go(), self.done_toast(t("সরানো হয়েছে", "Moved")))

    def star(self, files, on):
        async def go():
            for f in files:
                f["star"] = int(on); await self.cloud.save_meta(f)
        self.cloud.run(go(), self.done_toast(t("স্টার দেওয়া হয়েছে", "Starred") if on else t("স্টার সরানো হয়েছে", "Star removed")))

    def trash(self, files):
        self.cloud.run(self.cloud.trash(files), self.done_toast(t("রিসাইকেল বিনে সরানো হয়েছে", "Moved to recycle bin")))

    def restore(self, files):
        if files:
            self.cloud.run(self.cloud.restore(files), self.done_toast(t("ফিরিয়ে আনা হয়েছে", "Restored")))

    def purge(self, files):
        if files and confirm(self, t("স্থায়ীভাবে মুছবেন?", "Delete forever?"), num(len(files)) + t("টি ফাইল Telegram থেকেও মুছে যাবে। আর ফেরত আনা যাবে না।", " files will also be deleted from Telegram. This can't be undone."), t("মুছে ফেলুন", "Delete")):
            self.cloud.run(self.cloud.purge(files), self.done_toast(t("মুছে ফেলা হয়েছে", "Deleted")))

    def new_folder(self):
        n = ask(self, t("নতুন ফোল্ডার", "New folder"), t("ফোল্ডারের নাম", "Folder name"))
        if n and "/" not in n:
            base = self.cloud_page.path
            self.cloud.db.add_folder(("" if base == "/" else base) + "/" + n); self.refresh_current()

    def logout(self):
        if confirm(self, t("লগআউট করবেন?", "Log out?"), t("ক্লাউডের ফাইল Telegram-এ থেকে যাবে। আবার লগইন করলেই ফিরে আসবে।", "Cloud files stay in Telegram. Log in again and they come back."), t("লগআউট", "Log out")):
            self.cloud.run(self.cloud.logout(), lambda r, e: self.show_phone() if not e else toast(self, e))


def load_fonts():
    for f in ("HindSiliguri-Regular.ttf", "HindSiliguri-Bold.ttf"):
        QFontDatabase.addApplicationFont(os.path.join(HERE, "assets", f))


def main():
    QApplication.setAttribute(Qt.AA_EnableHighDpiScaling, True)
    QApplication.setAttribute(Qt.AA_UseHighDpiPixmaps, True)
    app = QApplication(sys.argv); app.setApplicationName("meghghor"); app.setDesktopFileName("meghghor")
    load_fonts(); app.setFont(QFont("Hind Siliguri", 11))
    app.setStyleSheet(qss())
    files = [a for a in sys.argv[1:] if not a.startswith("-") and os.path.isfile(a.replace("file://", ""))]
    if files:     # "Open with Meghghor" from the file manager: just the viewer, no login needed
        v = open_local_viewer(None, files[0].replace("file://", ""), [f.replace("file://", "") for f in files] if len(files) > 1 else None)
        v.setAttribute(Qt.WA_DeleteOnClose, False); v.finished.connect(app.quit)
        sys.exit(app.exec_())
    w = Main(); w.show()
    sys.exit(app.exec_())
