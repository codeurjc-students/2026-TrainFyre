#!/usr/bin/env sh
# Builds the two PMTiles files of the base map from the daily Protomaps build of OpenStreetMap:
#   world.pmtiles   the whole world at low zoom, as context
#   spain.pmtiles   Spain, with street detail near the lines (see regions.mjs)
# Only what the style of the web draws is kept (frontend/src/model/mapStyle.ts: its layers, and the kinds of roads and
# green areas): without names or shops, the files and what each rider downloads weigh about a third less.
#
# The workflow "Base map" runs it and publishes the files, which scripts/basemap.sh downloads. It needs curl, unzip, node,
# `pmtiles` (https://github.com/protomaps/go-pmtiles) and `tile-join` (https://github.com/felt/tippecanoe).
#
#   scripts/basemap-build/build.sh <output folder>
set -eu

HERE="$(cd "$(dirname "$0")" && pwd)"
OUT="${1:?the output folder is needed}"
LINES_URL="${LINES_URL:-https://ssl.renfe.com/ftransit/Fichero_CER_FOMENTO/fomento_transit.zip}"

LAYERS="-l earth -l landuse -l water -l roads -l buildings -l boundaries"
KINDS='{
  "roads": ["in", "kind", "minor_road", "medium_road", "major_road", "highway", "rail"],
  "landuse": ["in", "kind", "park", "nature_reserve", "forest", "wood", "grassland", "grass", "garden", "golf_course",
              "scrub", "meadow", "cemetery", "recreation_ground", "village_green"]
}'

# The newest daily build that exists, looking back up to a week.
SOURCE=""
for days in 0 1 2 3 4 5 6 7; do
    url="https://build.protomaps.com/$(date -u -d "-$days day" +%Y%m%d).pmtiles"
    if curl -fsIo /dev/null "$url"; then SOURCE="$url"; break; fi
done
[ -n "$SOURCE" ] || { echo "Base map: no Protomaps build of the last week can be reached" >&2; exit 1; }
echo "Base map: from $SOURCE"

mkdir -p "$OUT"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

curl -fsS --retry 3 -o "$WORK/lines.zip" "$LINES_URL"
unzip -q "$WORK/lines.zip" shapes.txt -d "$WORK"
node "$HERE/regions.mjs" "$WORK/shapes.txt" "$WORK"

# trim <file> <parts>: joins the parts, which do not share any zoom, with only what is drawn.
trim() {
    file="$OUT/$1"
    shift
    # shellcheck disable=SC2086 # the layers are several options
    tile-join --force --quiet --no-tile-size-limit $LAYERS --include=kind --feature-filter="$KINDS" -o "$file" "$@"
}

pmtiles extract "$SOURCE" "$WORK/world.pmtiles" --maxzoom=5
pmtiles extract "$SOURCE" "$WORK/view.pmtiles" --region="$WORK/spain.json" --minzoom=6 --maxzoom=10
pmtiles extract "$SOURCE" "$WORK/medium.pmtiles" --region="$WORK/networks.json" --minzoom=11 --maxzoom=12
pmtiles extract "$SOURCE" "$WORK/streets.pmtiles" --region="$WORK/lines.json" --minzoom=13 --maxzoom=14

trim world.pmtiles "$WORK/world.pmtiles"
trim spain.pmtiles "$WORK/view.pmtiles" "$WORK/medium.pmtiles" "$WORK/streets.pmtiles"
ls -lh "$OUT"/*.pmtiles
echo "Base map: done. Data © OpenStreetMap contributors, tiles by Protomaps (ODbL)."
