# Execution

This document explains how to run TrainFyre with Docker, without installing Java or Node.js, on a computer or on a server. To edit the code, see the [development guide](DEVELOPMENT.md).

- [Requirements](#requirements)
- [Run the published version](#run-the-published-version)
- [Run the development version](#run-the-development-version)
- [Deployment on a server](#deployment-on-a-server)
- [Configuration](#configuration)

## Requirements

- Windows and macOS: [Docker Desktop](https://docs.docker.com/desktop/)
- Linux: [Docker Engine](https://docs.docker.com/engine/install/) and the [Docker Compose plugin](https://docs.docker.com/compose/install/), version 2.34 or newer (it runs Compose files from DockerHub)

Ports 80 and 443 must be free. The limits of memory of the published version add up to about 1.4 GB.

## Two ways to run the application

| | Published version | Development version |
| --- | --- | --- |
| Compose file | `docker/docker-compose.yml` | `docker/docker-compose-dev.yml` |
| Application image | `escipion48/trainfyre:<version>` from DockerHub | Built locally from the source code (tag `dev`) |
| Previous configuration | None on a computer; a domain and passwords on a server | Certificate, JWT keys and `docker/.env` |
| Data | Kept in Docker volumes. Real maps and incidences, no accounts | Rebuilt on every start. Real maps and incidences, 3 sample accounts and sample statistics |
| Emails | Sent through the configured SMTP server | Caught by Mailpit, at <http://localhost:8025> |

In both versions the maps of EMT Madrid, Metro de Madrid and Renfe Cercanías Madrid are downloaded from their public GTFS sources about 20 seconds after the start, and the incidences of EMT Madrid and Renfe about 45 seconds after it and then every minute. An Internet connection is needed for them.

## Run the published version

### From DockerHub, without cloning the repository

The Compose file is published as an OCI artifact and works without any configuration:

```bash
docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.0 up -d -y
```

`-y` accepts the default values of the variables, which Compose otherwise shows and asks to confirm.

- **Latest version**: use the tag `latest` instead of `0.2.0`.
- **A specific version**: use its tag.

Open <https://localhost>. The certificate is signed by the local proxy, so the browser shows a warning that has to be accepted once.

There are no accounts at the beginning. To create an administrator, set these two variables when starting it:

```bash
TRAINFYRE_ADMIN_EMAIL=me@example.com TRAINFYRE_ADMIN_PASSWORD=a-long-password \
  docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.0 up -d -y
```

In PowerShell, set them before with `$env:TRAINFYRE_ADMIN_EMAIL = "me@example.com"`.

### From the repository

```bash
git clone https://github.com/codeurjc-students/2026-TrainFyre.git
cd 2026-TrainFyre
docker compose -f docker/docker-compose.yml up -d
```

To change the configuration, copy `docker/.env.example` to `docker/.env`, edit it and add `--env-file docker/.env` before `-f`.

### Stop it

```bash
docker compose -p trainfyre down        # keeps the data
docker compose -p trainfyre down -v     # also deletes the data, the certificate and the keys
```

The data is kept between restarts and updates, so the application can be started again without modifying the database.

## Run the development version

It needs [Git](https://git-scm.com/) and [OpenSSL](https://www.openssl.org/) (included in Git for Windows).

### 1. Create the local credentials

The development version serves HTTPS itself, so it needs a certificate (PKCS12 keystore) and a pair of RSA keys to sign the access tokens. They are read from `backend/TrainFyre/secrets/`, a folder that Git ignores. Choose a password for the keystore and use it later as `TRAINFYRE_TLS_PASSWORD`:

```bash
mkdir -p backend/TrainFyre/secrets
cd backend/TrainFyre/secrets

# Self-signed certificate for localhost, packed in a PKCS12 keystore
openssl req -x509 -newkey rsa:2048 -sha256 -nodes -days 365 \
  -keyout tls.key -out tls.crt -subj "/CN=localhost" \
  -addext "subjectAltName=DNS:localhost,IP:127.0.0.1" \
  -addext "basicConstraints=critical,CA:TRUE"
openssl pkcs12 -export -in tls.crt -inkey tls.key \
  -out trainfyre-local.p12 -name trainfyre-local \
  -passout pass:CHANGE_ME
rm tls.key

# RSA key pair for the access tokens
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out jwt-private.pem
openssl pkey -in jwt-private.pem -pubout -out jwt-public.pem

cd ../../..
```

On Linux the container runs as user `10001`, which must be able to read the files:

```bash
sudo chown 10001:10001 backend/TrainFyre/secrets/{trainfyre-local.p12,jwt-private.pem,jwt-public.pem}
sudo chmod 0400 backend/TrainFyre/secrets/{trainfyre-local.p12,jwt-private.pem,jwt-public.pem}
```

### 2. Create the environment file

```bash
cp docker/.env.example docker/.env
```

Replace the `change-me` values and the Garage keys, as the comments of the file explain.

### 3. Start it

```bash
docker compose --env-file docker/.env -f docker/docker-compose-dev.yml up -d --build
```

The first build can take several minutes. Then open <https://localhost> and accept the certificate.

### 4. Streets of the map (optional)

The development version does not download the base map by itself. `scripts/basemap.sh` generates it in the folder `basemap` of the repository; without it the map shows the lines without streets.

### Sample data

The accounts come from `backend/TrainFyre/src/main/resources/seed/users-postgresql.sql`. Their credentials are public, they exist only in the `dev` profile and their email is already confirmed:

| Email | Password | Role |
| --- | --- | --- |
| `admin@trainfyre.test` | `admin123456789` | `ADMIN` |
| `alice@trainfyre.test` | `TrainFyre-dev-Alice-2026!` | `USER` |
| `bob@trainfyre.test` | `TrainFyre-dev-Bob-2026!` | `USER` |

The first time each map is imported, made-up statistics of the previous 12 months, 8 weeks and last year are created so the statistics page has something to show. The repository also has 300 fictitious incidences and 3 fictitious maps, which are not loaded: `db/changelog/db.changelog-dev.yaml` explains how to turn them on.

### Stop it

```bash
docker compose --env-file docker/.env -f docker/docker-compose-dev.yml down
```

## Deployment on a server

The published Compose file is prepared for a Linux machine reached by SSH. The database is kept in a Docker volume, so updating the application does not delete the data.

### 1. Prepare the server

1. Install Docker Engine and the Compose plugin.
2. Open TCP ports 80 and 443 (and UDP 443 for HTTP/3) to the Internet. Let's Encrypt connects to them to check that the server owns the domain, so a certificate cannot be issued if the machine is only reachable inside a private network.
3. Create a DNS record of type `A` for the domain with the public IP of the server. Without a domain, leave `DOMAIN` empty: a free name made from the IP is used (`app-1-2-3-4.sslip.io`).

### 2. Copy the files

```bash
git clone --depth 1 --branch 0.2.0 https://github.com/codeurjc-students/2026-TrainFyre.git
cd 2026-TrainFyre
cp docker/.env.example docker/.env
chmod 600 docker/.env
```

Nothing else has to be copied. The first time, the container `basemap` downloads the streets of the map (about 130 MB, from the public builds of [Protomaps](https://protomaps.com/)) and keeps them in a volume; it took half a minute in the tests. The application does not wait for it. If the download fails, it is tried again up to five times, and meanwhile the map shows the lines without streets. The result is in `docker compose -p trainfyre logs basemap`, and this command tries again later:

```bash
docker compose --env-file docker/.env -f docker/docker-compose.yml up -d basemap
```

### 3. Configure `docker/.env`

These are the values a server needs; the [table below](#configuration) has the rest:

```bash
DOMAIN=trainfyre.example
DB_PASSWORD=<openssl rand -hex 24>
GARAGE_DEFAULT_ACCESS_KEY=GK<openssl rand -hex 12>
GARAGE_DEFAULT_SECRET_KEY=<openssl rand -hex 32>
GARAGE_RPC_SECRET=<openssl rand -hex 32>
TRAINFYRE_ADMIN_EMAIL=<your address>
TRAINFYRE_ADMIN_PASSWORD=<12 characters or more>
MAIL_USERNAME=<SMTP login>
MAIL_PASSWORD=<SMTP key>
```

Write the results of the commands, not the commands. The passwords of the database and of Garage are fixed when their volumes are created, so choose them before the first start.

### 4. Start it and check it

```bash
docker compose --env-file docker/.env -f docker/docker-compose.yml up -d
docker compose -p trainfyre ps        # app and db must be healthy
curl -I https://trainfyre.example
```

The command returns when the application is healthy and the proxy has started. The proxy requests the certificate in the first start and renews it before it expires. If the browser does not trust the page, the reason is in `docker compose -p trainfyre logs proxy`.

Once the administrator exists, `TRAINFYRE_ADMIN_PASSWORD` can be removed from the file together with `TRAINFYRE_ADMIN_EMAIL`: an account that already exists is never changed.

### 5. Update to another version

```bash
docker exec trainfyre-db-1 pg_dump -U trainfyre trainfyre > backup.sql    # backup, just in case
# set IMAGE_TAG in docker/.env
docker compose --env-file docker/.env -f docker/docker-compose.yml pull
docker compose --env-file docker/.env -f docker/docker-compose.yml up -d
```

Liquibase updates the database schema when the new version starts. Version 0.1.0 did not have this mechanism and identified the accounts by username instead of email, so its database cannot be updated to 0.2.0: start with an empty one.

### Store the incidences in ScyllaDB (optional)

Set `INCIDENCE_STORE=scylla` and `COMPOSE_PROFILES=scylla` in `docker/.env`. It adds a container limited to 1 GB. The incidences are not copied from one storage to the other, but the current ones are imported again within a minute. PostgreSQL is the default because it listed incidences faster on machines of 2, 4 and 8 cores: see the [comparison](TESTING.md#postgresql-or-scylladb-for-the-incidences).

## Configuration

Every variable is optional unless it says otherwise. The template is `docker/.env.example`.

| Variable | Used by | Description |
| --- | --- | --- |
| `DB_PASSWORD` | both | Password of PostgreSQL. Required in development; `trainfyre` by default in the published version, where the database is not reachable from outside Docker. Change it on a server |
| `GARAGE_DEFAULT_ACCESS_KEY`, `GARAGE_DEFAULT_SECRET_KEY`, `GARAGE_DEFAULT_BUCKET`, `GARAGE_RPC_SECRET` | both | Credentials of the avatar storage. The access key is `GK` followed by 24 hexadecimal characters; the secret key and the RPC secret have 64. Required in development. Change them on a server |
| `APP_MEMORY`, `DB_MEMORY` | both, published | Memory limits of the application (`768m`) and the database (`384m`) |
| `DOCKERHUB_USERNAME` | both | DockerHub account that owns the image (`escipion48`) |
| `TRAINFYRE_TLS_PASSWORD` | development | Required. Password of the keystore |
| `TRAINFYRE_SECRETS_DIR` | development | Folder of the keystore and the JWT keys (`../backend/TrainFyre/secrets`, relative to the Compose file) |
| `IMAGE_TAG` | published | Version of the image (`0.2.0`), or `latest` |
| `DOMAIN` | published | Domain of the certificate (`localhost`) |
| `HTTP_PORT`, `HTTPS_PORT` | published | Ports of the host (`80` and `443`). Let's Encrypt needs those two |
| `TRAINFYRE_PUBLIC_URL` | published | Start of the links in the emails (`https://<DOMAIN>`). Set it if `DOMAIN` is empty |
| `TRAINFYRE_ADMIN_EMAIL`, `TRAINFYRE_ADMIN_PASSWORD` | published | Administrator created at startup if no account has that email |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | published | SMTP server (Brevo by default). Without a login nobody can confirm an account, and the accounts that are not confirmed are deleted after 24 hours |
| `TRAINFYRE_BASEMAP_DIR` | published | Folder of the host for the base map, instead of a Docker volume. The files that it already has are not downloaded |
| `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_PATH_STYLE` | published | Another S3-compatible storage for the avatars instead of Garage |
| `INCIDENCE_STORE`, `COMPOSE_PROFILES` | published | `scylla` in both to store the incidences in ScyllaDB (`postgres`) |
