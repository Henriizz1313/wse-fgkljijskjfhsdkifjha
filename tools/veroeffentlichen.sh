#!/bin/sh
# Gibt die Version aus gradle.properties für die automatischen Updates frei.
# Vorher: Version erhöht, gebaut (build/libs), gepusht. Holt den Release von GitHub, vergleicht ihn mit dem eigenen Build,
# unterschreibt ihn und pusht update.json. Erst danach laden die Spieler ihn.
set -e
cd "$(dirname "$0")/.."
R=Henriizz1313/wse-fgkljijskjfhsdkifjha
V=$(sed -n 's/^mod_version=//p' gradle.properties | tr -d '\r')
U="https://github.com/$R/releases/download/v$V/henriizz-mod-$V.jar"
OWN="build/libs/henriizz-mod-$V.jar"
[ -f "$OWN" ] || { echo "Erst bauen: $OWN fehlt"; exit 1; }
[ "$(git ls-remote origin refs/tags/v$V | cut -f1)" = "$(git rev-parse HEAD)" ] || { echo "Release v$V fehlt oder gehört zu einem anderen Commit"; exit 1; }
curl -sSfL -o build/release.jar "$U"
python -I - "$OWN" build/release.jar <<'P'
import sys, zipfile
A, B = (zipfile.ZipFile(p) for p in sys.argv[1:])
a, b = ({i.filename: i.CRC for i in z.infolist()} for z in (A, B))
# Textdateien dürfen sich nur in den Zeilenenden von Windows unterscheiden
text = lambda z, k: z.read(k).replace(b"\r\n", b"\n")
same = lambda k: a.get(k) == b.get(k) or k in a and k in b and k.endswith((".json", ".accesswidener", ".MF")) and text(A, k) == text(B, k)
d = sorted(k for k in a.keys() | b.keys() if not same(k))
print(len(b), "Dateien,", len(d), "anders", d[:15])
sys.exit(1 if d else 0)
P
"${JAVA_HOME:+$JAVA_HOME/bin/}java" tools/UpdateSign.java sign "$V" build/release.jar "$U"
git add update.json
git commit -qm "Update $V freigegeben"
git push -q origin main
echo "Freigegeben: $V"
