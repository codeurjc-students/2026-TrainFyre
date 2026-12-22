#!/usr/bin/env bash
# Compares PostgreSQL and ScyllaDB as the storage of the incidences on machines of different sizes. For each size it
# starts the published Compose file with its containers sharing that number of cores, with an empty database, and runs
# IncidenceStoreSimulation with few and with many stored incidences: once to warm up, which is discarded, and REPEAT
# times to measure. The storage that is not measured is not running.
#
#   docker build -f docker/Dockerfile --build-arg AOT_PROFILES=prod -t escipion48/trainfyre:ci .
#   scripts/compare-incidence-stores.sh              every size and storage
#   SIZES=2 STORES=postgres scripts/compare-incidence-stores.sh
#
# The reports go to load-reports/incidence-store/<cores>-cores/<storage>-<incidences>-run<n>. The machine needs some
# cores more than the largest size, because Gatling runs on it too. Ports 80 and 443 must be free.
set -euo pipefail

cd "$(dirname "$0")/.."
ROOT="$PWD"
SIZES="${SIZES:-2 4 8}"
STORES="${STORES:-postgres scylla}"
VOLUMES="${VOLUMES:-300 20000}"
REPEAT="${REPEAT:-3}"
OUT="$ROOT/load-reports/incidence-store"
WORK="$ROOT/load-reports/.work"
HOST=trainfyre.localhost
mkdir -p "$WORK"

# Paths for programs that are not part of the shell (only Windows needs the translation).
native() { local path="$1"; if command -v cygpath > /dev/null; then cygpath -m "$path"; else echo "$path"; fi; }

# Java does not send the name of "localhost" in the TLS handshake and the proxy needs it.
echo "127.0.0.1 $HOST localhost" > "$WORK/hosts"

export DOMAIN="$HOST" IMAGE_TAG="${IMAGE_TAG:-ci}"
export TRAINFYRE_ADMIN_EMAIL=admin@trainfyre.test TRAINFYRE_ADMIN_PASSWORD=admin123456789

stack() {
  docker compose -p trainfyre-compare -f docker/docker-compose.yml -f "$(native "$WORK/machine.yml")" "$@"
}

# Everything, with or without ScyllaDB, so nothing of the previous case is left.
clean() { COMPOSE_PROFILES=scylla stack down -v > /dev/null 2>&1; }

# machine <cores>: the resources of each container, larger on a larger machine
machine() {
  local cores="$1" cpus="0-$(($1 - 1))" pool db shards scylla scylla_limit buffers
  case "$cores" in
    2) APP_MEMORY=768m db=384m buffers=128MB pool=10 shards=1 scylla=512M scylla_limit=1g ;;
    4) APP_MEMORY=1536m db=1g buffers=256MB pool=15 shards=2 scylla=2G scylla_limit=4g ;;
    8) APP_MEMORY=3g db=2g buffers=512MB pool=25 shards=4 scylla=4G scylla_limit=6g ;;
    *) echo "Unknown size: $cores" >&2; exit 1 ;;
  esac
  export APP_MEMORY DB_MEMORY="$db"
  cat > "$WORK/machine.yml" <<EOF
services:
  proxy: { cpuset: "$cpus", mem_limit: 512m }
  garage: { cpuset: "$cpus" }
  app:
    cpuset: "$cpus"
    environment: { DB_POOL_SIZE: "$pool", MAIL_HOST: localhost, MAIL_PORT: "1" }
  db:
    cpuset: "$cpus"
    command: ["postgres", "-c", "max_connections=40", "-c", "random_page_cost=1.1", "-c", "shared_buffers=$buffers"]
  scylla:
    cpuset: "$cpus"
    command: ["--smp", "$shards", "--memory", "$scylla", "--overprovisioned", "1", "--developer-mode", "1"]
    mem_limit: $scylla_limit
EOF
}

simulate() {
  local volume="$1" report="$2" warm_up="$3" phase="$4"
  (cd backend/TrainFyre && ./mvnw -B -ntp gatling:test \
    -Dgatling.simulationClass=es.codeurjc.students.trainfyre.load.IncidenceStoreSimulation \
    -DbaseUrl="https://$HOST" -DstoredIncidences="$volume" -DwarmUpSeconds="$warm_up" -DphaseSeconds="$phase" \
    -Dgatling.jvmArgs="-Djdk.net.hosts.file=$(native "$WORK/hosts")") > "$WORK/last-run.log" 2>&1 \
    || { tail -30 "$WORK/last-run.log"; return 1; }
  mkdir -p "$report"
  cp -r "$(ls -td backend/TrainFyre/target/gatling/incidencestoresimulation-* | head -1)/." "$report/"
  cp "$WORK/last-run.log" "$report/run.log"
}

(cd backend/TrainFyre && ./mvnw -B -ntp -q test-compile)

for cores in $SIZES; do
  machine "$cores"
  for store in $STORES; do
    export INCIDENCE_STORE="$store"
    clean
    if [[ "$store" == scylla ]]; then export COMPOSE_PROFILES=scylla; else export COMPOSE_PROFILES=; fi
    stack up -d > "$WORK/up.log" 2>&1 || { tail -20 "$WORK/up.log"; exit 1; }
    # The maps and incidences of the providers are imported in the first minute.
    until curl -ksf --resolve "$HOST:443:127.0.0.1" "https://$HOST/api/v2/incidences?page=0&size=1" 2> /dev/null \
      | grep -qE '"totalElements":[1-9][0-9]{2}'; do sleep 3; done
    for volume in $VOLUMES; do
      simulate "$volume" "$WORK/warm-up" 60 10
      for run in $(seq 1 "$REPEAT"); do
        report="$OUT/$cores-cores/$store-$volume-run$run"
        simulate "$volume" "$report" 10 30
        docker stats --no-stream --format '{{.Name}} {{.CPUPerc}} {{.MemUsage}}' | grep trainfyre-compare > "$report/memory.txt"
        echo "$(date +%T) $cores cores, $store, $volume incidences, run $run"
      done
    done
  done
done
clean
