#!/usr/bin/env sh
# Downloads the two PMTiles files of the self-hosted base map:
#   world.pmtiles   the whole world at low zoom, as context
#   spain.pmtiles   Spain, with street detail near the lines
# They are built by the workflow "Base map" (scripts/basemap-build), which publishes them as a release of the repository.
# They are only downloaded once: again when this script asks for another release, and then they replace the previous ones.
# A file is only used if its content is the one that was published, which its SHA-256 says.
#
# The published Compose file runs it by itself. For the development version, run it by hand; it needs curl or wget:
#
#   scripts/basemap.sh                 in ./basemap (ignored by git)
#   BASEMAP_DIR=/data scripts/basemap.sh
set -eu

# The workflow writes these three values in the notes of the release that it publishes.
RELEASE="basemap-1"
WORLD_SHA256="5e4873eebf8a4cb6c3d6601ae3e90f4452cb523712fe1833c489f9f560c04434"
SPAIN_SHA256="e9ed3d4afcd0a8a1daf2ba4e9fdfc691cf0916a3c3e242dac90e99d8ba666c08"
SOURCE="${BASEMAP_SOURCE:-https://github.com/codeurjc-students/2026-TrainFyre/releases/download/$RELEASE}"
OUT="${BASEMAP_DIR:-$(dirname "$0")/../basemap}"
# What is in the folder, written when everything has arrived.
INSTALLED="$OUT/release"

if [ -f "$INSTALLED" ] && [ "$(cat "$INSTALLED")" = "$RELEASE" ]; then
    echo "Base map: $RELEASE is already here"
    exit 0
fi

# sha256 <file>: macOS has another command
sha256() {
    path="$1"
    if command -v sha256sum >/dev/null 2>&1; then sha256sum "$path"; else shasum -a 256 "$path"; fi | cut -d ' ' -f 1
}

# download <file> <sha256>: a file that is not complete, or is another one, never has its final name.
download() {
    file="$1"
    expected="$2"
    echo "Base map: downloading $file from $SOURCE"
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL --retry 3 -o "$OUT/$file.part" "$SOURCE/$file"
    else
        wget -q -O "$OUT/$file.part" "$SOURCE/$file"
    fi || {
        rm -f "$OUT/$file.part"
        echo "Base map: the download failed. The map keeps the streets it had, or shows the lines alone." >&2
        exit 1
    }
    if [ "$(sha256 "$OUT/$file.part")" != "$expected" ]; then
        rm -f "$OUT/$file.part"
        echo "Base map: $file is not the file that was published, so it is not used. The map keeps the streets it had." >&2
        exit 1
    fi
    chmod 644 "$OUT/$file.part"
    mv "$OUT/$file.part" "$OUT/$file"
}

mkdir -p "$OUT"
download world.pmtiles "$WORLD_SHA256"
download spain.pmtiles "$SPAIN_SHA256"
# Until version 0.2.1 there was only detail of Madrid.
rm -f "$OUT/madrid.pmtiles"
echo "$RELEASE" > "$INSTALLED"
ls -lh "$OUT"/*.pmtiles
echo "Base map: done. Data © OpenStreetMap contributors, tiles by Protomaps (ODbL)."
