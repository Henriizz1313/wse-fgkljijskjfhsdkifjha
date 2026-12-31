#!/bin/sh
# Key deaktivieren oder wieder freigeben und gleich hochladen: sh tools/sperren.sh sperren Name  |  sh tools/sperren.sh frei Name
# Wirkt bei Spielern ab Mod-Version 2.2.0 nach höchstens etwa 10 Minuten.
set -e
cd "$(dirname "$0")/.."
"${JAVA_HOME:+$JAVA_HOME/bin/}java" tools/KeySperren.java "$@"
[ "$1" = liste ] && exit 0
git add sperren.json
git commit -qm "Sperrliste aktualisiert" -- sperren.json
git push -q origin main
echo "Hochgeladen"
