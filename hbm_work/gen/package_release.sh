#!/usr/bin/env bash
# Builds the production jars and assembles a CurseForge-style modpack zip.
#
#   bash hbm_work/gen/package_release.sh
#
# Output (hbm1201comunity/ is git-ignored):
#   hbm1201comunity/dist/mods/fireflytechcore-<v>.jar
#   hbm1201comunity/dist/mods/hbm1201machine-<v>.jar
#   hbm1201comunity/dist/pack/               <- modpack source tree
#   hbm1201comunity/dist/hbm-nuclear-tech-1.20.1-<v>.zip
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE_DIR="$ROOT/hbm1.20.1_core/hbm1201core"
MACH_DIR="$ROOT/hbm1.20.1_machine/hbm1201machine"
DIST="$ROOT/hbm1201comunity/dist"

if [ -z "${JAVA_HOME:-}" ]; then
    for j in "$HOME/.jdks/ms-17.0.20.1" "/c/Program Files/Java/jdk-17"; do
        [ -x "$j/bin/java.exe" ] && export JAVA_HOME="$j" && break
    done
fi
[ -n "${JAVA_HOME:-}" ] || { echo "JAVA_HOME not found (need JDK 17)"; exit 1; }

mod_ver() { grep -m1 '^mod_version=' "$1" | cut -d= -f2 | tr -d '\r'; }
MC_VER=$(grep -m1 '^minecraft_version=' "$MACH_DIR/gradle.properties" | cut -d= -f2 | tr -d '\r')
FORGE_VER=$(grep -m1 '^forge_version=' "$MACH_DIR/gradle.properties" | cut -d= -f2 | tr -d '\r')
TB_VER=$(grep -m1 '^terrablender_version=' "$MACH_DIR/gradle.properties" | cut -d= -f2 | tr -d '\r')
JEI_VER=$(grep -m1 '^jei_version=' "$MACH_DIR/gradle.properties" | cut -d= -f2 | tr -d '\r')
CORE_VER=$(mod_ver "$CORE_DIR/gradle.properties")
MOD_VER=$(mod_ver "$MACH_DIR/gradle.properties")
CORE_JAR="fireflytechcore-$CORE_VER.jar"
MOD_JAR="hbm1201machine-$MOD_VER.jar"

echo "== 1/4  publish core $CORE_VER"
(cd "$CORE_DIR" && ./gradlew publish --offline -q)

echo "== 2/4  build machine $MOD_VER (production, devmonitor stripped)"
(cd "$MACH_DIR" && ./gradlew clean build -Pdevmonitor.skipInstrument --offline -q)

echo "== 3/4  stage jars"
rm -rf "$DIST"
mkdir -p "$DIST/mods" "$DIST/pack/overrides/mods"
cp "$CORE_DIR/build/libs/$CORE_JAR" "$DIST/mods/"
cp "$MACH_DIR/build/libs/$MOD_JAR" "$DIST/mods/"
cp "$DIST/mods/$CORE_JAR" "$DIST/mods/$MOD_JAR" "$DIST/pack/overrides/mods/"

echo "== 4/4  assemble modpack"
cat > "$DIST/pack/manifest.json" <<EOF
{
  "minecraft": {
    "version": "$MC_VER",
    "modLoaders": [
      { "id": "forge-$FORGE_VER", "primary": true }
    ]
  },
  "manifestType": "minecraftModpack",
  "manifestVersion": 1,
  "name": "HBM Nuclear Tech",
  "version": "$MOD_VER",
  "author": "FireFlyProject",
  "files": [],
  "overrides": "overrides"
}
EOF
cp "$ROOT/hbm1201comunity/pack.png" "$DIST/pack/pack.png"

cat > "$DIST/pack/README.txt" <<EOF
HBM Nuclear Tech $MOD_VER for Minecraft $MC_VER

Bundled in overrides/mods:
  $CORE_JAR
  $MOD_JAR

Required from CurseForge (add before exporting):
  TerraBlender $TB_VER   (required)
  JEI $JEI_VER           (optional, recommended)

The manifest's "files" list is empty on purpose: add the two CurseForge
dependencies through the launcher so it fills in the correct project/file IDs.
EOF

# bsdtar writes spec-compliant zip entries (forward slashes); PowerShell's
# Compress-Archive stores backslashes, which breaks CurseForge/launcher readers.
TAR="/c/Windows/System32/tar.exe"
[ -x "$TAR" ] || { echo "bsdtar not found at $TAR"; exit 1; }
(cd "$DIST/pack" && "$TAR" --format zip -cf "$DIST/hbm-nuclear-tech-1.20.1-$MOD_VER.zip" \
    manifest.json pack.png README.txt overrides)

echo
echo "release jars: $DIST/mods"
echo "modpack zip : $DIST/hbm-nuclear-tech-1.20.1-$MOD_VER.zip"
