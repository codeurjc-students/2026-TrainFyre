#!/usr/bin/env sh
# Generates the PMTiles files of the self-hosted base map in ./basemap (ignored by git):
#   world.pmtiles   the whole world at low zoom, as context
#   madrid.pmtiles  the region of Madrid with street detail
# They are extracts of the daily Protomaps build of OpenStreetMap, so only the needed byte ranges are
# downloaded. Needs the `pmtiles` command line tool: https://github.com/protomaps/go-pmtiles/releases
#
#   scripts/basemap.sh                 world and Madrid
#   BASEMAP_DIR=/data scripts/basemap.sh
set -eu

OUT="${BASEMAP_DIR:-$(dirname "$0")/../basemap}"
WORLD_MAX_ZOOM="${WORLD_MAX_ZOOM:-5}"
MADRID_MAX_ZOOM="${MADRID_MAX_ZOOM:-15}"
# west,south,east,north: the community of Madrid with some margin, which covers every nucleus of Renfe.
# frontend/src/model/mapView.ts (MADRID_COVERAGE) keeps the map inside this rectangle: change both together.
MADRID_BBOX="${MADRID_BBOX:--4.6,39.8,-3.0,41.0}"

command -v pmtiles >/dev/null 2>&1 || {
    echo "The pmtiles tool is missing: download it from https://github.com/protomaps/go-pmtiles/releases" >&2
    exit 1
}

# The newest daily build that exists, looking back up to a week.
SOURCE=""
for days in 0 1 2 3 4 5 6 7; do
    day="$(date -u -d "-$days day" +%Y%m%d 2>/dev/null || date -u -v-"$days"d +%Y%m%d)"
    url="https://build.protomaps.com/$day.pmtiles"
    if curl -fsI "$url" >/dev/null 2>&1; then SOURCE="$url"; break; fi
done
[ -n "$SOURCE" ] || { echo "No Protomaps build found in the last week" >&2; exit 1; }

mkdir -p "$OUT"
echo "Source: $SOURCE"
pmtiles extract "$SOURCE" "$OUT/world.pmtiles" --maxzoom="$WORLD_MAX_ZOOM"
pmtiles extract "$SOURCE" "$OUT/madrid.pmtiles" --bbox="$MADRID_BBOX" --maxzoom="$MADRID_MAX_ZOOM"
ls -lh "$OUT"/*.pmtiles
echo "Base map data © OpenStreetMap contributors, tiles by Protomaps (ODbL)."
