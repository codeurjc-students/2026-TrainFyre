#!/usr/bin/env bash
# Checks that the last release can be updated to the image that is being tested, and that it works again after going back,
# with the database that the new version has already changed. Both write and read incidences. If the new version brings another
# PostgreSQL, only the application goes back, because the previous Compose file starts a PostgreSQL that cannot read its data.
#   IMAGE_TAG=ci TRAINFYRE_ADMIN_EMAIL=... TRAINFYRE_ADMIN_PASSWORD=... .github/scripts/upgrade-test.sh
set -euo pipefail

BASE_URL="${BASE_URL:-https://localhost}"
NEW_IMAGE_TAG="${IMAGE_TAG:?}"
PREVIOUS="${PREVIOUS:-$(git tag --list '[0-9]*' --sort=-v:refname | head -n 1)}"
NEW_FILE=docker/docker-compose.yml
PREVIOUS_FILE=docker/docker-compose-previous.yml

trap 'rm -f "$PREVIOUS_FILE"' EXIT
git show "$PREVIOUS:$NEW_FILE" > "$PREVIOUS_FILE"

request() { curl -ksSf --max-time 20 "$@"; }

# start <image tag> <Compose file>: "up" ends when the application is healthy, because the proxy waits for it
start() {
  local image_tag="$1" compose_file="$2"
  echo "== Version $image_tag"
  IMAGE_TAG="$image_tag" docker compose -p trainfyre -f "$compose_file" up -d --quiet-pull --scale basemap=0
  for _ in $(seq 1 20); do
    if request -o /dev/null "$BASE_URL/actuator/health" 2> /dev/null; then return; fi
    sleep 3
  done
  echo "FAIL version $image_tag does not answer"
  exit 1
}

create_incidence() {
  local name="$1" token
  token="$(request "$BASE_URL/api/v2/auth/login" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$TRAINFYRE_ADMIN_EMAIL\",\"password\":\"$TRAINFYRE_ADMIN_PASSWORD\"}" | jq -r .accessToken)"
  request -o /dev/null "$BASE_URL/api/v2/incidences" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d "{
    \"affectedNetwork\": { \"provider\": \"smoke\", \"mapExternalId\": \"1\", \"lineExternalIds\": [\"$name\"] },
    \"occurrence\": { \"timestamp\": \"$(date -u +%Y-%m-%dT%H:%M:%SZ)\", \"duration\": \"PT45M\" },
    \"description\": { \"name\": \"$name\", \"summary\": \"Upgrade test\" },
    \"classification\": { \"severity\": \"MODERATE\", \"cause\": \"TECHNICAL_PROBLEM\" } }"
  echo "ok   created $name"
}

expect_incidences() {
  local expected="$1" actual
  actual="$(docker compose -p trainfyre -f "$NEW_FILE" exec -T db \
    psql -U trainfyre -d trainfyre -Atc "select count(*) from incidence where map_provider = 'smoke'")"
  request -o /dev/null "$BASE_URL/api/v2/incidences?page=0&size=100"
  [[ "$actual" == "$expected" ]] || { echo "FAIL expected $expected incidences, got $actual"; exit 1; }
  echo "ok   the $expected incidences are kept"
}

# The data of an update belongs to the user of the application, which is not a superuser
expect_own_user() {
  local actual
  actual="$(docker compose -p trainfyre -f "$NEW_FILE" exec -T db psql -U trainfyre -d trainfyre -Atc \
    "select (select rolsuper from pg_roles where rolname = current_user), count(*) from pg_tables where schemaname = 'public' and tableowner <> current_user")"
  [[ "$actual" == "f|0" ]] || { echo "FAIL superuser and tables of another owner: $actual"; exit 1; }
  echo "ok   the application has its own database user"
}

start "$PREVIOUS" "$PREVIOUS_FILE"
create_incidence before-the-update
start "$NEW_IMAGE_TAG" "$NEW_FILE"
expect_incidences 1
expect_own_user
create_incidence after-the-update

# The major version of PostgreSQL of a Compose file
database_of() {
  local compose_file="$1"
  sed -n 's/.*&db-image postgres:\([0-9]*\).*/\1/p' "$compose_file"
}
going_back_file="$PREVIOUS_FILE"
if [[ "$(database_of "$PREVIOUS_FILE")" != "$(database_of "$NEW_FILE")" ]]; then going_back_file="$NEW_FILE"; fi
start "$PREVIOUS" "$going_back_file"
expect_incidences 2
create_incidence after-going-back
echo "Upgrade test passed: $PREVIOUS, $NEW_IMAGE_TAG and back"
