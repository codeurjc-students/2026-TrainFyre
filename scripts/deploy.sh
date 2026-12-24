#!/usr/bin/env sh
# Installs or updates the published version of TrainFyre on a Linux server with Docker.
#
#   scripts/deploy.sh <domain> <administrator email>     first time
#   scripts/deploy.sh                                    later: applies the changes of docker/.env, such as IMAGE_TAG
#
# The first time it writes docker/.env with random passwords; afterwards that file is never changed. The domain can be ""
# to use a free name made from the public IP. If the database is already running, a copy is saved in backups/ before
# anything changes. Any other argument is passed to "docker compose up".
set -eu

cd "$(dirname "$0")/.."
ENV_FILE=docker/.env
PROJECT=trainfyre

fail() { echo "ERROR: $1" >&2; exit 1; }
compose() { docker compose -p "$PROJECT" --env-file "$ENV_FILE" -f docker/docker-compose.yml "$@"; }
# random <bytes>: twice as many hexadecimal characters
random() { bytes="$1"; od -An -tx1 -N"$bytes" /dev/urandom | tr -d ' \n'; }
value_of() { key="$1"; sed -n "s/^$key=//p" "$ENV_FILE" | tail -n 1; }

command -v docker >/dev/null 2>&1 || fail "Docker is not installed: https://docs.docker.com/engine/install/"
docker info >/dev/null 2>&1 || fail "Docker is not running, or this user cannot use it (try with sudo)"
docker compose version >/dev/null 2>&1 || fail "the Docker Compose plugin is not installed: https://docs.docker.com/compose/install/"

if [ ! -f "$ENV_FILE" ]; then
    [ $# -ge 2 ] || fail "usage the first time: scripts/deploy.sh <domain> <administrator email>"
    case "$1" in *://* | */* | *' '*) fail "write only the name of the domain, without https:// or slashes" ;; *) ;; esac
    case "$2" in ?*@?*) ;; *) fail "'$2' is not an email address" ;; esac

    umask 077
    sed -e "s|^DOMAIN=.*|DOMAIN=$1|" \
        -e "s|^TRAINFYRE_ADMIN_EMAIL=.*|TRAINFYRE_ADMIN_EMAIL=$2|" \
        -e "s|^TRAINFYRE_ADMIN_PASSWORD=.*|TRAINFYRE_ADMIN_PASSWORD=${TRAINFYRE_ADMIN_PASSWORD:-$(random 12)}|" \
        -e "s|^DB_PASSWORD=.*|DB_PASSWORD=$(random 24)|" \
        -e "s|^GARAGE_DEFAULT_ACCESS_KEY=.*|GARAGE_DEFAULT_ACCESS_KEY=GK$(random 12)|" \
        -e "s|^GARAGE_DEFAULT_SECRET_KEY=.*|GARAGE_DEFAULT_SECRET_KEY=$(random 32)|" \
        -e "s|^GARAGE_RPC_SECRET=.*|GARAGE_RPC_SECRET=$(random 32)|" \
        docker/.env.example > "$ENV_FILE.new"
    mv "$ENV_FILE.new" "$ENV_FILE"
    shift 2
    echo "Created $ENV_FILE with random passwords"
else
    case "${1:-}" in "" | -*) ;; *) fail "$ENV_FILE already exists: change the domain or the administrator there and run the script without them" ;; esac
fi

if [ -n "$(compose ps -q --status running db 2>/dev/null)" ]; then
    mkdir -p backups
    backup="backups/$(date +%Y%m%d-%H%M%S).sql"
    (umask 077; compose exec -T db pg_dump -U trainfyre trainfyre > "$backup") || fail "the backup failed, nothing was changed"
    echo "Database saved in $backup"
fi

compose pull --quiet || echo "Some image could not be downloaded; the ones on this machine will be used"
compose up -d "$@" || {
    compose ps -a
    fail "some service did not start: the table above shows which one. Details: docker compose -p $PROJECT logs"
}

domain="$(value_of DOMAIN)"
echo
compose ps
echo

# Whether browsers trust the certificate, which is requested during the first minute.
certificate_is_valid() {
    for _ in 1 2 3 4 5 6 7 8 9 10 11 12; do
        if curl -fsS --max-time 10 -o /dev/null "https://$domain/actuator/health" 2>/dev/null; then return 0; fi
        sleep 5
    done
    return 1
}

if [ -z "$domain" ]; then
    echo "TrainFyre is running. Its address is in: docker compose -p $PROJECT logs proxy"
    echo "Write it in TRAINFYRE_PUBLIC_URL of $ENV_FILE and run this script again, so the links of the emails work"
elif [ "$domain" = localhost ]; then
    echo "TrainFyre is running at https://localhost, with a certificate that browsers do not trust"
elif ! command -v curl >/dev/null 2>&1; then
    echo "TrainFyre is running. Open https://$domain to check the certificate (it can take a minute the first time)"
elif certificate_is_valid; then
    echo "TrainFyre is running at https://$domain with a valid certificate"
else
    echo "WARNING: the application is running, but https://$domain does not answer with a valid certificate. Check that:" >&2
    echo "  - the domain points to the public IP of this server" >&2
    echo "  - ports 80 and 443 are open from the Internet, not only from the network of the server" >&2
    echo "  Details: docker compose -p $PROJECT logs proxy" >&2
fi
echo "Administrator: $(value_of TRAINFYRE_ADMIN_EMAIL). Password: grep TRAINFYRE_ADMIN_PASSWORD $ENV_FILE"
[ -n "$(value_of MAIL_PASSWORD)" ] || echo "WARNING: MAIL_USERNAME and MAIL_PASSWORD are empty in $ENV_FILE, so nobody can confirm an account"
echo "The streets of the map are downloading: docker compose -p $PROJECT logs basemap"
