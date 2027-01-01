#!/bin/sh
# Baut die 3D-Figuren: sh tools/figuren/bauen.sh <Bild.png> [Figur ...]   (KOPF=1 zeigt die Köpfe groß)
cd "$(dirname "$0")/../.."
JB="${JAVA_HOME:-/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot}/bin"
JOML=$(find ~/.gradle/caches/modules-2 -name "joml-1.10.8.jar" | head -1); JOML=$(cygpath -w "$JOML" 2>/dev/null || echo "$JOML")
mkdir -p build/figuren
[ -n "$NURBILD" ] || "$JB/javac" -encoding UTF-8 -nowarn -d build/figuren -cp "$JOML" src/main/java/net/henrysmod/FigShade.java src/main/java/net/henrysmod/FigMesh.java src/main/java/net/henrysmod/FigRig.java tools/figuren/*.java || exit 1
B="$1"; shift
"$JB/java" -Dkopf=${KOPF:+true} ${LAUF:+-Dlauf=1} -Djava.awt.headless=true -cp "build/figuren;$JOML" Main ${ZIEL:-src/main/resources/assets/henrysmod/figuren} "$B" "$@"
