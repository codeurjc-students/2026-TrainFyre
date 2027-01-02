#!/usr/bin/env bash
# Checks that scripts/basemap.sh refuses a file of the map that is not the one that was published, and keeps the previous one.
set -euo pipefail

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
mkdir "$work/source" "$work/map"
echo "another content" | tee "$work/source/world.pmtiles" > "$work/source/spain.pmtiles"
echo "the streets of before" > "$work/map/world.pmtiles"

if output="$(BASEMAP_SOURCE="file://$work/source" BASEMAP_DIR="$work/map" sh scripts/basemap.sh 2>&1)"; then
  echo "FAIL a file with another content was accepted"
  exit 1
fi
[[ "$output" == *"is not the file that was published"* ]] || { echo "FAIL it ended for another reason: $output"; exit 1; }
[[ "$(cat "$work/map/world.pmtiles")" == "the streets of before" && "$(ls "$work/map")" == world.pmtiles ]] \
  || { echo "FAIL the folder of the map has changed:"; ls -l "$work/map"; exit 1; }
echo "ok   a file of the map with another content is refused"
