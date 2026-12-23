"""Line icons drawn with QPainter (same look as the phone app), tinted by the theme."""
import math
from PyQt5.QtCore import Qt, QPointF, QRectF
from PyQt5.QtGui import QPainter, QPen, QPainterPath, QPixmap, QIcon, QColor, QBrush, QLinearGradient


def _cloud(p, cx, cy, h):
    path = QPainterPath()
    path.moveTo(cx - h * 0.55, cy + h * 0.45)
    path.cubicTo(cx - h * 1.0, cy + h * 0.45, cx - h * 1.0, cy - h * 0.2, cx - h * 0.5, cy - h * 0.15)
    path.cubicTo(cx - h * 0.45, cy - h * 0.75, cx + h * 0.35, cy - h * 0.8, cx + h * 0.45, cy - h * 0.2)
    path.cubicTo(cx + h * 0.95, cy - h * 0.2, cx + h * 0.95, cy + h * 0.45, cx + h * 0.5, cy + h * 0.45)
    path.closeSubpath()
    p.drawPath(path)


def draw(p, name, cx, cy, s, color):
    h = s / 2
    pen = QPen(QColor(color)); pen.setWidthF(max(1.2, s * 0.085)); pen.setCapStyle(Qt.RoundCap); pen.setJoinStyle(Qt.RoundJoin)
    p.setPen(pen); p.setBrush(Qt.NoBrush)
    L = lambda x1, y1, x2, y2: p.drawLine(QPointF(cx + x1 * h, cy + y1 * h), QPointF(cx + x2 * h, cy + y2 * h))
    R = lambda x1, y1, x2, y2, r: p.drawRoundedRect(QRectF(cx + x1 * h, cy + y1 * h, (x2 - x1) * h, (y2 - y1) * h), r * h, r * h)
    C = lambda x, y, r: p.drawEllipse(QPointF(cx + x * h, cy + y * h), r * h, r * h)

    def poly(pts, close=False):
        path = QPainterPath(); path.moveTo(cx + pts[0][0] * h, cy + pts[0][1] * h)
        for x, y in pts[1:]:
            path.lineTo(cx + x * h, cy + y * h)
        if close:
            path.closeSubpath()
        p.drawPath(path)

    def arrow(x, y, sz, up):
        d = -1 if up else 1
        poly([(x - sz, y - d * sz), (x, y), (x + sz, y - d * sz)])

    if name == "cloud":
        _cloud(p, cx, cy, h)
    elif name == "home":
        poly([(-0.8, -0.05), (0, -0.8), (0.8, -0.05)]); poly([(-0.6, -0.2), (-0.6, 0.78), (0.6, 0.78), (0.6, -0.2)]); R(-0.2, 0.2, 0.2, 0.78, 0.08)
    elif name in ("image", "gallery"):
        R(-0.82, -0.68, 0.82, 0.68, 0.2); C(0.35, -0.25, 0.14); poly([(-0.82, 0.45), (-0.25, -0.1), (0.2, 0.35), (0.45, 0.12), (0.82, 0.45)])
    elif name == "folder":
        poly([(-0.85, 0.7), (-0.85, -0.65), (-0.25, -0.65), (-0.08, -0.42), (0.85, -0.42), (0.85, 0.7)], True)
    elif name == "trash":
        L(-0.75, -0.55, 0.75, -0.55); poly([(-0.55, -0.55), (-0.45, 0.8), (0.45, 0.8), (0.55, -0.55)]); poly([(-0.25, -0.55), (-0.2, -0.82), (0.2, -0.82), (0.25, -0.55)])
        L(-0.12, -0.25, -0.12, 0.5); L(0.12, -0.25, 0.12, 0.5)
    elif name == "transfer":
        L(-0.35, 0.75, -0.35, -0.7); arrow(-0.35, -0.72, 0.28, True); L(0.35, -0.75, 0.35, 0.7); arrow(0.35, 0.72, 0.28, False)
    elif name == "gear":
        C(0, 0, 0.26); C(0, 0, 0.58)
        for i in range(8):
            a = math.pi * 2 * i / 8
            L(math.cos(a) * 0.6, math.sin(a) * 0.6, math.cos(a) * 0.86, math.sin(a) * 0.86)
    elif name == "upload":
        L(0, 0.4, 0, -0.7); arrow(0, -0.72, 0.35, True); L(-0.7, 0.75, 0.7, 0.75)
    elif name == "download":
        L(0, -0.75, 0, 0.35); arrow(0, 0.37, 0.35, False); L(-0.7, 0.75, 0.7, 0.75)
    elif name in ("star", "starf"):
        path = QPainterPath()
        for i in range(10):
            r = 0.9 if i % 2 == 0 else 0.4
            a = -math.pi / 2 + i * math.pi / 5
            x, y = cx + math.cos(a) * r * h, cy + math.sin(a) * r * h
            path.moveTo(x, y) if i == 0 else path.lineTo(x, y)
        path.closeSubpath()
        if name == "starf":
            p.setBrush(QBrush(QColor(color)))
        p.drawPath(path)
    elif name == "search":
        C(-0.15, -0.15, 0.5); L(0.22, 0.22, 0.75, 0.75)
    elif name == "plus":
        L(-0.65, 0, 0.65, 0); L(0, -0.65, 0, 0.65)
    elif name == "close":
        L(-0.55, -0.55, 0.55, 0.55); L(0.55, -0.55, -0.55, 0.55)
    elif name == "check":
        poly([(-0.6, 0.02), (-0.18, 0.45), (0.65, -0.4)])
    elif name == "lock":
        R(-0.62, -0.1, 0.62, 0.8, 0.15); p.drawArc(QRectF(cx - 0.38 * h, cy - 0.75 * h, 0.76 * h, 0.9 * h), 0, 180 * 16); L(0, 0.22, 0, 0.45)
    elif name == "shield":
        poly([(0, -0.85), (0.7, -0.55), (0.62, 0.25), (0, 0.85), (-0.62, 0.25), (-0.7, -0.55)], True); poly([(-0.3, 0), (-0.05, 0.25), (0.35, -0.2)])
    elif name == "more":
        for x in (-0.55, 0, 0.55):
            C(x, 0, 0.08)
    elif name == "back":
        poly([(0.25, -0.6), (-0.35, 0), (0.25, 0.6)])
    elif name == "next":
        poly([(-0.25, -0.6), (0.35, 0), (-0.25, 0.6)])
    elif name in ("file", "doc", "apk", "zip", "music", "video"):
        poly([(-0.6, -0.85), (0.25, -0.85), (0.65, -0.45), (0.65, 0.85), (-0.6, 0.85)], True)
        if name == "doc":
            L(-0.3, -0.1, 0.35, -0.1); L(-0.3, 0.2, 0.35, 0.2); L(-0.3, 0.5, 0.15, 0.5)
        elif name == "video":
            p.setBrush(QBrush(QColor(color))); poly([(-0.2, -0.2), (0.35, 0.15), (-0.2, 0.5)], True)
        elif name == "music":
            C(-0.12, 0.45, 0.16); L(0.04, 0.45, 0.04, -0.3); L(0.04, -0.3, 0.35, -0.15)
        elif name == "zip":
            for k in range(4):
                L(-0.05, -0.6 + k * 0.25, 0.1, -0.6 + k * 0.25)
            R(-0.15, 0.4, 0.2, 0.65, 0.05)
        elif name == "apk":
            R(-0.35, 0.0, 0.35, 0.55, 0.12); L(-0.2, -0.15, -0.3, -0.35); L(0.2, -0.15, 0.3, -0.35)
    elif name == "grid":
        for x in (-0.75, 0.1):
            for y in (-0.75, 0.1):
                R(x, y, x + 0.65, y + 0.65, 0.18)
    elif name == "list":
        for y in (-0.5, 0, 0.5):
            C(-0.65, y, 0.06); L(-0.35, y, 0.7, y)
    elif name == "sync":
        p.drawArc(QRectF(cx - 0.7 * h, cy - 0.7 * h, 1.4 * h, 1.4 * h), 30 * 16, 150 * 16)
        p.drawArc(QRectF(cx - 0.7 * h, cy - 0.7 * h, 1.4 * h, 1.4 * h), 210 * 16, 150 * 16)
        arrow(0.62, -0.32, 0.22, False); arrow(-0.62, 0.32, 0.22, True)
    elif name == "logout":
        poly([(0.1, -0.8), (-0.7, -0.8), (-0.7, 0.8), (0.1, 0.8)]); L(-0.2, 0, 0.8, 0); poly([(0.5, -0.3), (0.8, 0), (0.5, 0.3)])
    elif name == "sort":
        L(-0.7, -0.5, 0.7, -0.5); L(-0.45, 0, 0.45, 0); L(-0.2, 0.5, 0.2, 0.5)
    elif name == "edit":
        poly([(-0.7, 0.7), (-0.65, 0.35), (0.35, -0.65), (0.65, -0.35), (-0.35, 0.65)], True)
    elif name == "move":
        poly([(-0.85, 0.7), (-0.85, -0.65), (-0.25, -0.65), (-0.08, -0.42), (0.85, -0.42), (0.85, 0.7)], True); L(-0.3, 0.15, 0.35, 0.15); poly([(0.1, -0.1), (0.35, 0.15), (0.1, 0.4)])
    elif name == "eye":
        path = QPainterPath(); path.moveTo(cx - 0.85 * h, cy); path.quadTo(cx, cy - 0.85 * h, cx + 0.85 * h, cy); path.quadTo(cx, cy + 0.85 * h, cx - 0.85 * h, cy)
        p.drawPath(path); C(0, 0, 0.22)
    elif name == "restore":
        p.drawArc(QRectF(cx - 0.7 * h, cy - 0.7 * h, 1.4 * h, 1.4 * h), 90 * 16, 270 * 16); arrow(0, -0.7, 0.22, False)
    elif name == "lang":
        C(0, 0, 0.8); L(-0.8, 0, 0.8, 0); p.drawEllipse(QRectF(cx - 0.35 * h, cy - 0.8 * h, 0.7 * h, 1.6 * h))
    elif name == "palette":
        C(0, 0, 0.8); C(-0.3, -0.3, 0.1); C(0.2, -0.4, 0.1); C(0.4, 0.05, 0.1)
    elif name == "info":
        C(0, 0, 0.8); L(0, -0.05, 0, 0.45); C(0, -0.35, 0.04)
    elif name == "user":
        C(0, -0.3, 0.32); p.drawArc(QRectF(cx - 0.7 * h, cy + 0.1 * h, 1.4 * h, 1.3 * h), 0, 180 * 16)
    elif name == "pie":
        C(0, 0, 0.8); L(0, 0, 0, -0.8); L(0, 0, 0.6, 0.5)
    elif name == "play":
        p.setBrush(QBrush(QColor(color))); poly([(-0.4, -0.65), (0.65, 0), (-0.4, 0.65)], True)
    elif name == "pause":
        p.setBrush(QBrush(QColor(color))); R(-0.55, -0.65, -0.15, 0.65, 0.1); R(0.15, -0.65, 0.55, 0.65, 0.1)
    elif name == "minus":
        L(-0.65, 0, 0.65, 0)
    elif name == "fit":
        poly([(-0.8, -0.35), (-0.8, -0.8), (-0.35, -0.8)]); poly([(0.35, -0.8), (0.8, -0.8), (0.8, -0.35)])
        poly([(0.8, 0.35), (0.8, 0.8), (0.35, 0.8)]); poly([(-0.35, 0.8), (-0.8, 0.8), (-0.8, 0.35)])
    elif name == "up":
        poly([(-0.6, 0.25), (0, -0.35), (0.6, 0.25)])
    elif name == "down":
        poly([(-0.6, -0.25), (0, 0.35), (0.6, -0.25)])
    elif name == "external":
        poly([(-0.1, -0.7), (-0.75, -0.7), (-0.75, 0.75), (0.7, 0.75), (0.7, 0.1)]); L(-0.05, 0.05, 0.75, -0.75); poly([(0.25, -0.75), (0.75, -0.75), (0.75, -0.25)])
    elif name == "code":
        poly([(-0.35, -0.55), (-0.85, 0), (-0.35, 0.55)]); poly([(0.35, -0.55), (0.85, 0), (0.35, 0.55)]); L(0.15, -0.75, -0.15, 0.75)
    elif name == "github":
        C(0, 0, 0.82); p.drawArc(QRectF(cx - 0.36 * h, cy - 0.45 * h, 0.72 * h, 0.7 * h), 0, 360 * 16); L(-0.15, 0.25, -0.15, 0.78); L(0.15, 0.25, 0.15, 0.78)
        L(-0.3, -0.42, -0.36, -0.68); L(0.3, -0.42, 0.36, -0.68)
    elif name == "heart":
        path = QPainterPath(); path.moveTo(cx, cy + 0.75 * h)
        path.cubicTo(cx - 1.1 * h, cy - 0.05 * h, cx - 0.6 * h, cy - 0.95 * h, cx, cy - 0.35 * h)
        path.cubicTo(cx + 0.6 * h, cy - 0.95 * h, cx + 1.1 * h, cy - 0.05 * h, cx, cy + 0.75 * h); p.drawPath(path)
    elif name == "bug":
        p.drawEllipse(QRectF(cx - 0.42 * h, cy - 0.4 * h, 0.84 * h, 1.15 * h)); L(0, -0.1, 0, 0.7); L(-0.42, 0.15, -0.8, 0.0); L(0.42, 0.15, 0.8, 0.0)
        L(-0.42, 0.45, -0.8, 0.65); L(0.42, 0.45, 0.8, 0.65); L(-0.2, -0.4, -0.4, -0.75); L(0.2, -0.4, 0.4, -0.75)
    elif name == "update":
        p.drawArc(QRectF(cx - 0.72 * h, cy - 0.72 * h, 1.44 * h, 1.44 * h), 60 * 16, 300 * 16); arrow(0.36, -0.62, 0.24, False)
        L(0, -0.3, 0, 0.3); arrow(0, 0.32, 0.22, False)
    elif name == "open":
        poly([(-0.85, 0.7), (-0.85, -0.65), (-0.25, -0.65), (-0.08, -0.42), (0.6, -0.42), (0.6, -0.15)]); poly([(-0.85, 0.7), (-0.5, -0.15), (0.9, -0.15), (0.6, 0.7)], True)
    else:
        C(0, 0, 0.6)


def icon(name, color, size=64):
    pm = QPixmap(size, size); pm.fill(Qt.transparent)
    p = QPainter(pm); p.setRenderHint(QPainter.Antialiasing)
    draw(p, name, size / 2, size / 2, size * 0.62, color)
    p.end()
    return QIcon(pm)


def tile(name, fg, bg, size=128, radius=0.26):
    """A rounded square with an icon: used for files without a thumbnail."""
    pm = QPixmap(size, size); pm.fill(Qt.transparent)
    p = QPainter(pm); p.setRenderHint(QPainter.Antialiasing)
    p.setPen(Qt.NoPen); p.setBrush(QColor(bg)); p.drawRoundedRect(QRectF(0, 0, size, size), size * radius, size * radius)
    draw(p, name, size / 2, size / 2, size * 0.36, fg)
    p.end()
    return pm


def emblem(size=128):
    """App logo (same artwork as the phone app)."""
    import os
    pm = QPixmap(os.path.join(os.path.dirname(os.path.abspath(__file__)), "assets", "meghghor.png"))
    return pm.scaled(size, size, Qt.KeepAspectRatio, Qt.SmoothTransformation)


KIND_COLOR = {"image": "#3B82F6", "video": "#8B5CF6", "music": "#EC4899", "doc": "#F59E0B", "zip": "#14B8A6", "apk": "#22C55E", "file": "#6B7280"}
