#!/usr/bin/env sh
# Generates the PMTiles files of the self-hosted base map:
#   world.pmtiles   the whole world at low zoom, as context
#   madrid.pmtiles  the region of Madrid with street detail
# They are extracts of the daily Protomaps build of OpenStreetMap, so only the needed byte ranges are downloaded. A file
# that already exists is kept: delete it to download a newer one.
#
# The published Compose file runs it by itself the first time. For the development version, run it by hand; it needs the
# `pmtiles` command line tool (https://github.com/protomaps/go-pmtiles/releases) and wget or curl:
#
#   scripts/basemap.sh                 world and Madrid, in ./basemap (ignored by git)
#   BASEMAP_DIR=/data scripts/basemap.sh
set -eu

OUT="${BASEMAP_DIR:-$(dirname "$0")/../basemap}"
WORLD_MAX_ZOOM="${WORLD_MAX_ZOOM:-5}"
MADRID_MAX_ZOOM="${MADRID_MAX_ZOOM:-15}"
# west,south,east,north: the community of Madrid with some margin, which covers every nucleus of Renfe.
# frontend/src/model/mapView.ts (MADRID_COVERAGE) keeps the map inside this rectangle: change both together.
MADRID_BBOX="${MADRID_BBOX:--4.6,39.8,-3.0,41.0}"

fail() {
    echo "Base map: $1. The map will show the lines without streets." >&2
    exit 1
}

exists() {
    address="$1"
    if command -v curl >/dev/null 2>&1; then curl -fsI "$address" >/dev/null 2>&1; else wget -q --spider "$address" 2>/dev/null; fi
}

# The day some days ago, for the date commands of GNU, BusyBox (seconds with @) and macOS (-r).
day_before() {
    seconds=$(($(date +%s) - $1 * 86400))
    date -u -d "@$seconds" +%Y%m%d 2>/dev/null || date -u -r "$seconds" +%Y%m%d
}

# extract <file> <pmtiles options>: a file that is not complete never has its final name.
extract() {
    file="$OUT/$1"
    shift
    pmtiles extract "$SOURCE" "$file.part" "$@" || { rm -f "$file.part"; fail "the download failed"; }
    chmod 644 "$file.part"
    mv "$file.part" "$file"
}

if [ -s "$OUT/world.pmtiles" ] && [ -s "$OUT/madrid.pmtiles" ]; then
    echo "Base map: the files already exist"
    exit 0
fi
command -v pmtiles >/dev/null 2>&1 || fail "the pmtiles tool is missing (https://github.com/protomaps/go-pmtiles/releases)"

# The newest daily build that exists, looking back up to a week.
SOURCE=""
for days in 0 1 2 3 4 5 6 7; do
    url="https://build.protomaps.com/$(day_before "$days").pmtiles"
    if exists "$url"; then SOURCE="$url"; break; fi
done
[ -n "$SOURCE" ] || fail "no Protomaps build of the last week can be reached"

mkdir -p "$OUT"
echo "Base map: extracting from $SOURCE"
[ -s "$OUT/world.pmtiles" ] || extract world.pmtiles --maxzoom="$WORLD_MAX_ZOOM"
[ -s "$OUT/madrid.pmtiles" ] || extract madrid.pmtiles --bbox="$MADRID_BBOX" --maxzoom="$MADRID_MAX_ZOOM"
ls -lh "$OUT"/*.pmtiles
echo "Base map: done. Data © OpenStreetMap contributors, tiles by Protomaps (ODbL)."
