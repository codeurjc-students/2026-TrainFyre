#!/usr/bin/env bash
# Checks a running published version (docker/docker-compose.yml on localhost): HTTPS, the client, the public API, the
# session of the administrator, and that the data and the sessions survive a restart of the application.
#   TRAINFYRE_ADMIN_EMAIL=... TRAINFYRE_ADMIN_PASSWORD=... COMPOSE_FILE=docker/docker-compose.yml .github/scripts/smoke-test.sh
set -euo pipefail

BASE_URL="${BASE_URL:-https://localhost}"

request() {
  # The certificate of localhost is signed by the proxy itself, so it is not verified.
  curl -ksS --max-time 20 "$@"
}

expect() {
  local expected="$1" name="$2" actual
  shift 2
  actual="$(request -o /dev/null -w '%{http_code}' "$@")"
  if [[ "$actual" != "$expected" ]]; then
    echo "FAIL $name: expected $expected, got $actual"
    exit 1
  fi
  echo "ok   $name ($actual)"
}

# The proxy starts when the application is healthy, so an answer means that everything is ready.
wait_until_ready() {
  for _ in $(seq 1 60); do
    if request -f -o /dev/null "$BASE_URL/actuator/health" 2> /dev/null; then return; fi
    sleep 3
  done
  echo "FAIL the application is not ready after three minutes"
  exit 1
}

login() {
  request -X POST "$BASE_URL/api/v2/auth/login" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$TRAINFYRE_ADMIN_EMAIL\",\"password\":\"$TRAINFYRE_ADMIN_PASSWORD\"}" \
    | sed -n 's/.*"accessToken" *: *"\([^"]*\)".*/\1/p'
}

wait_until_ready
expect 308 "HTTP redirects to HTTPS" "${BASE_URL/https:/http:}/"
expect 200 "health" "$BASE_URL/actuator/health"
[[ "$(request "$BASE_URL/actuator/info")" == *'"version":"'* ]] || { echo "FAIL the application does not tell its version"; exit 1; }
echo "ok   version"
expect 200 "client" "$BASE_URL/"
expect 200 "client route" "$BASE_URL/incidencias"
expect 404 "an address that does not exist" "$BASE_URL/no-existe" -H 'Accept: text/html'
expect 200 "robots.txt" "$BASE_URL/robots.txt"
expect 200 "sitemap.xml" "$BASE_URL/sitemap.xml"
expect 200 "image of the shared links" "$BASE_URL/og-image.jpg"
[[ "$(request "$BASE_URL/")" == *"content=\"$BASE_URL/og-image.jpg\""* ]] || { echo "FAIL the home page does not give the complete address of its preview"; exit 1; }
echo "ok   preview of the shared links"
expect 200 "maps" "$BASE_URL/api/v2/maps?page=0&size=10"
expect 200 "incidences" "$BASE_URL/api/v2/incidences?page=0&size=10"
expect 401 "accounts need a session" "$BASE_URL/api/v2/users/me"

token="$(login)"
[[ -n "$token" ]] || { echo "FAIL the administrator cannot sign in"; exit 1; }
expect 200 "administrator session" "$BASE_URL/api/v2/users/me" -H "Authorization: Bearer $token"

external_id="smoke-$RANDOM"
location="$(request -D - -o /dev/null -X POST "$BASE_URL/api/v2/maps" -H "Authorization: Bearer $token" \
  -H 'Content-Type: application/json' \
  -d "{\"metadata\":{\"provider\":\"smoke\",\"externalId\":\"$external_id\",\"name\":\"Smoke\",\"timezone\":\"Europe/Madrid\"},\"lines\":[]}" \
  | tr -d '\r' | sed -n 's/^[Ll]ocation: //p')"
[[ "$location" == "$BASE_URL/api/v2/maps/"* ]] || { echo "FAIL wrong Location of a new map: '$location'"; exit 1; }
echo "ok   Location keeps the public address"

# The application owns its database and nothing else, and the superuser only enters from inside the container
[[ "$(docker compose exec -T db psql -U trainfyre -d trainfyre -Atc 'select rolsuper from pg_roles where rolname = current_user')" == f ]] \
  || { echo "FAIL the application is a superuser of the database"; exit 1; }
superuser="$(docker compose exec -T db sh -c 'PGPASSWORD="$POSTGRES_PASSWORD" psql -h db -U postgres -d trainfyre -c "select 1"' 2>&1 || true)"
[[ "$superuser" == *"password authentication failed"* ]] || { echo "FAIL the superuser of the database: $superuser"; exit 1; }
echo "ok   the application has its own database user"

# Each container reaches only the ones that it uses. "db localhost" only proves that the check works from there
reaches() {
  local from="$1" to="$2" port="$3"
  docker compose exec -T "$from" sh -c "nc -z -w 3 $to $port" > /dev/null 2>&1
}
for allowed in "proxy app 8080" "app db 5432" "app garage 3900" "db localhost 5432"; do
  # shellcheck disable=SC2086
  reaches $allowed || { echo "FAIL no connection: $allowed"; exit 1; }
done
for forbidden in "proxy db 5432" "proxy garage 3900" "db garage 3900" "db proxy 443" "db 1.1.1.1 443"; do
  # shellcheck disable=SC2086
  if reaches $forbidden; then echo "FAIL it should not connect: $forbidden"; exit 1; fi
done
echo "ok   the containers only reach the ones that they use"

for service in proxy app db garage; do
  limits="$(docker inspect -f '{{.HostConfig.CapDrop}} {{.HostConfig.SecurityOpt}}' "$(docker compose ps -q "$service")")"
  [[ "$limits" == "[ALL] [no-new-privileges:true]" ]] || { echo "FAIL privileges of $service: $limits"; exit 1; }
done
for service in proxy app; do
  if docker compose exec -T "$service" touch /usr/written 2> /dev/null; then echo "FAIL $service can change its disk"; exit 1; fi
done
echo "ok   the containers have no spare privileges"

if ! docker compose exec -T db sh -c 'set -e; for copy in /backups/*.dump; do pg_restore --list "$copy" > /dev/null; done'; then
  echo "FAIL there is no valid copy of the database from before the installation"
  exit 1
fi
echo "ok   the database was copied before the application started"

docker compose restart app > /dev/null
wait_until_ready

expect 200 "the data survives a restart" "$location"
expect 200 "the session survives a restart" "$BASE_URL/api/v2/users/me" -H "Authorization: Bearer $token"
expect 204 "cleanup" -X DELETE "$location" -H "Authorization: Bearer $token"
echo "Smoke test passed"
