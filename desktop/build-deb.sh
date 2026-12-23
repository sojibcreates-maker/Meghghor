#!/bin/bash
# Builds meghghor_<ver>_all.deb for Deepin / UOS / Ubuntu / Debian.
set -e
D=$(cd "$(dirname "$0")" && pwd); V=$(python3 -c "import re;print(re.search(r'VERSION = \"(.*?)\"', open('$D/src/meghghor/core.py').read()).group(1))")
P=$D/out/pkg; rm -rf $P; mkdir -p $P/DEBIAN $P/opt/meghghor $P/usr/bin $P/usr/share/applications $P/usr/share/icons/hicolor/192x192/apps $P/usr/share/pixmaps
cp -r $D/src/meghghor $D/src/lib $P/opt/meghghor/; find $P -name __pycache__ -prune -exec rm -rf {} +
printf '#!/bin/sh\nexec /usr/bin/python3 /opt/meghghor/meghghor/__main__.py "$@"\n' > $P/usr/bin/meghghor; chmod 755 $P/usr/bin/meghghor
cp $D/src/meghghor/assets/meghghor.png $P/usr/share/icons/hicolor/192x192/apps/meghghor.png; cp $D/src/meghghor/assets/meghghor.png $P/usr/share/pixmaps/meghghor.png
cat > $P/usr/share/applications/meghghor.desktop <<E2
[Desktop Entry]
Type=Application
Name=Meghghor
Name[bn]=মেঘঘর
GenericName=Telegram Cloud
GenericName[bn]=টেলিগ্রাম ক্লাউড
Comment=Unlimited cloud storage in your own Telegram
Comment[bn]=আপনার নিজের Telegram-এ আনলিমিটেড ক্লাউড
Exec=meghghor %F
Icon=meghghor
Terminal=false
Categories=Network;FileTransfer;Utility;
Keywords=cloud;telegram;backup;storage;
StartupWMClass=meghghor
MimeType=image/png;image/jpeg;image/gif;image/webp;image/bmp;image/svg+xml;video/mp4;video/x-matroska;video/webm;video/quicktime;audio/mpeg;audio/ogg;audio/flac;audio/x-wav;audio/mp4;application/pdf;text/plain;text/markdown;text/csv;text/html;application/json;application/zip;application/vnd.android.package-archive;application/vnd.openxmlformats-officedocument.wordprocessingml.document;application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;application/vnd.openxmlformats-officedocument.presentationml.presentation;application/vnd.oasis.opendocument.text;
Actions=open-file;

[Desktop Action open-file]
Name=Open a file
Name[bn]=ফাইল খুলুন
Exec=meghghor --open
E2
cat > $P/DEBIAN/control <<E2
Package: meghghor
Version: $V
Section: net
Priority: optional
Architecture: all
Depends: python3 (>= 3.8), python3-pyqt5, python3-pyqt5.qtmultimedia, libqt5multimedia5-plugins, poppler-utils
Recommends: python3-cryptography, gstreamer1.0-plugins-good, gstreamer1.0-libav, policykit-1 | pkexec
Maintainer: Md Sojib Hossain <noreply@meghghor.app>
Homepage: https://github.com/sojibcreates-maker/Meghghor
Description: Meghghor - unlimited cloud in your own Telegram
 Store files, photos and backups in a private channel of your own Telegram account.
 Works together with the Meghghor Android app (same cloud, same encryption).
 Developed by Md Sojib Hossain. Open source, no ads.
E2
printf '#!/bin/sh\nupdate-desktop-database -q /usr/share/applications 2>/dev/null || true\ngtk-update-icon-cache -q /usr/share/icons/hicolor 2>/dev/null || true\n' > $P/DEBIAN/postinst; chmod 755 $P/DEBIAN/postinst
chmod -R go-w $P; dpkg-deb --root-owner-group --build $P $D/out/meghghor_${V}_all.deb >/dev/null
echo $D/out/meghghor_${V}_all.deb
