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

In both versions the maps of EMT Madrid, Metro de Madrid and the *Cercanías* networks of Renfe in all Spain are downloaded from their public GTFS sources about 20 seconds after the start, with the stops and the timetables of EMT Madrid and Renfe. The trains of Renfe are read about 30 seconds after the start and then every 20 seconds, and the incidences of EMT Madrid and Renfe about 45 seconds after it and then every minute. An Internet connection is needed for them.

## Run the published version

### From DockerHub, without cloning the repository

The Compose file is published as an OCI artifact and works without any configuration:

```bash
docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.2 up -d -y
```

`-y` accepts the default values of the variables, which Compose otherwise shows and asks to confirm.

- **Latest version**: use the tag `latest` instead of `0.2.2`.
- **A specific version**: use its tag.

Open <https://localhost>. The certificate is signed by the local proxy, so the browser shows a warning that has to be accepted once.

There are no accounts at the beginning. There are two ways to sign in.

**With the sample accounts**, to try the application on a computer. They are described in [Sample data](#sample-data):

```bash
TRAINFYRE_DATA=dev docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.2 up -d -y
```

They are created in the first start and kept afterwards. Their passwords are public, so never do this on a server.

**With an own administrator**, without adding any sample data to the database:

```bash
TRAINFYRE_ADMIN_EMAIL=me@example.com TRAINFYRE_ADMIN_PASSWORD=a-long-password \
  docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.2 up -d -y
```

In PowerShell, set them before with `$env:TRAINFYRE_ADMIN_EMAIL = "me@example.com"`.

### From the repository

```bash
git clone --branch 0.2.2 https://github.com/codeurjc-students/2026-TrainFyre.git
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

The development version does not download the base map by itself. `scripts/basemap.sh` downloads it (about 250 MB) in the folder `basemap` of the repository; without it the map shows the lines without streets.

### Sample data

The accounts come from `backend/TrainFyre/src/main/resources/seed/users-postgresql.sql`. Their credentials are public and their email is already confirmed. The development version always has them; the published one only with `TRAINFYRE_DATA=dev`:

| Email | Password | Role |
| --- | --- | --- |
| `admin@trainfyre.test` | `admin123456789` | `ADMIN` |
| `alice@trainfyre.test` | `TrainFyre-dev-Alice-2026!` | `USER` |
| `bob@trainfyre.test` | `TrainFyre-dev-Bob-2026!` | `USER` |

In the development version, the first time each map is imported, made-up statistics of the previous 12 months, 8 weeks and last year, and of each day since the last month that is over, are created so the statistics page has something to show. The lines of Renfe also get made-up trips of the last 62 days, for their punctuality and their score, and the account of Alice follows lines of Renfe, EMT and Metro, for its week and its alerts. None of it exists outside the `dev` profile. The repository also has 300 fictitious incidences and 3 fictitious maps, which are not loaded: `db/changelog/db.changelog-dev.yaml` explains how to turn them on.

### Stop it

```bash
docker compose --env-file docker/.env -f docker/docker-compose-dev.yml down
```

## Deployment on a server

The published version is installed on a Linux machine reached by SSH with one command. The database runs in Docker Compose and its data is in a volume of the server, so updating the application does not delete it.

### 1. What is needed

| Requirement | Detail |
| --- | --- |
| Machine | Linux on an x86-64 processor (the image is not published for ARM), with 2 cores, 2 GB of memory and about 6 GB of free disk, of which the archive of readings takes 1 GB at most. It was measured with 2 cores (see [Optimizations](OPTIMIZATIONS.md)) |
| Software | [Docker Engine](https://docs.docker.com/engine/install/) with the [Compose plugin](https://docs.docker.com/compose/install/linux/) 2.23.1 or newer, and Git. The user has to be able to run `docker` (or use `sudo`) |
| Network | TCP ports 80 and 443 open **from the Internet**, and free on the machine. Let's Encrypt connects to them to give the certificate, so it is not possible if the server is only reachable from the network of the university. Outgoing connections are also needed, to download the images, the maps and the incidences |
| Domain | A DNS record of type `A` with the public IP of the server. Without a domain, a free name made from the IP can be used |
| Email | An SMTP login and key, to send the confirmations and alerts. The author provides them apart: they are not in the repository |

### 2. Install it

```bash
git clone --depth 1 --branch 0.2.2 https://github.com/codeurjc-students/2026-TrainFyre.git
cd 2026-TrainFyre
scripts/deploy.sh trainfyre.example administrator@example.com
```

The two values are the domain and the email of the administrator. Write `""` as the domain to use a free name made from the IP. The script:

1. checks that Docker works;
2. creates `docker/.env` with random passwords, readable only by its owner;
3. downloads the images and starts everything: the proxy that gets the certificate, the application, the database and the storage of the avatars;
4. checks that the page has a valid certificate and, if not, says what to look at.

The rest happens by itself: the administrator and the keys of the sessions are created, the maps and incidences are imported in the first minute, and the streets of the map are downloaded in the background. If that download fails, the application works without streets and it is tried again up to five times.

The password of the administrator is in the file:

```bash
grep TRAINFYRE_ADMIN_PASSWORD docker/.env
```

### 3. Configure the email

Write `MAIL_USERNAME` and `MAIL_PASSWORD` in `docker/.env` and run `scripts/deploy.sh` again, without arguments. Until then the application works, but nobody can confirm an account or receive alerts, and the accounts that are not confirmed are deleted after 24 hours.

### 4. Check it

1. Open the domain: the browser must show the page without warnings, with the lines of EMT Madrid and their incidences.
2. Sign in at `/acceso` with the administrator.
3. Create an account at `/registro` and confirm it with the link of the email.

### 5. Update to another version

```bash
git fetch --depth 1 origin tag <version> && git checkout <version>
# write the same version in IMAGE_TAG, in docker/.env
scripts/deploy.sh
```

The first version with PostgreSQL 19 copies the data of 18 by itself, which took 15 seconds with a database of 155 MB. The folder of 18 stays in the volume, so for a while the database needs double the space.

A copy of the database is saved before the new version starts (see [Copies of the database](#copies-of-the-database)), and Liquibase updates the schema when it does. Version 0.1.0 did not have this mechanism and identified the accounts by username instead of email, so its database cannot be updated to 0.2.0.

### 6. If something fails

| Problem | What to do |
| --- | --- |
| The browser does not trust the certificate | `docker compose -p trainfyre logs proxy`. Usually the domain does not point to the server yet or port 80 is closed |
| `port is already allocated` | Another program, such as Apache or Nginx, uses port 80 or 443: stop it |
| The application does not start | `docker compose -p trainfyre logs app db db-backup db-upgrade`. It does not start if the database could not be copied, for example because the disk is full. The data of PostgreSQL 18 is never changed, so after making room it is enough to start it again |
| The map has no streets | `docker compose -p trainfyre logs basemap`, and run `scripts/deploy.sh` to try again |
| No emails arrive | `docker compose -p trainfyre logs app`, looking for *could not be delivered*. The network may block port 587 |

The application starts again by itself after a failure or a restart of the machine. To stop it, `docker compose -p trainfyre down`; with `-v` it also deletes the data.

### Copies of the database

Each time the containers are started for an update, the service `db-backup` saves a copy of the database, and the new version only starts if that ends well. The last five are kept in the volume `trainfyre_db-backups`, or in the folder of `TRAINFYRE_BACKUP_DIR`. The same version is copied at most once a day. The images of the avatars are not in the copy.

They are on the same machine as the database, so they protect from a faulty update and not from losing the server. To take one out:

```bash
docker exec trainfyre-db-1 ls /backups
docker cp trainfyre-db-1:/backups/<copy> .
```

To restore one, **which deletes everything saved after it**:

```bash
docker stop trainfyre-app-1
docker exec trainfyre-db-1 pg_restore -U postgres -d postgres --clean --if-exists --create /backups/<copy>
```

Then start the version that the copy belongs to, or `docker start trainfyre-app-1` to continue with the same one.

### Keys of the storage

Garage keeps the avatars, and only the application can reach it. `scripts/deploy.sh` writes random keys; anywhere else, generate them:

```bash
echo "GARAGE_DEFAULT_ACCESS_KEY=GK$(openssl rand -hex 12)"
echo "GARAGE_DEFAULT_SECRET_KEY=$(openssl rand -hex 32)"
echo "GARAGE_RPC_SECRET=$(openssl rand -hex 32)"
```

They can be changed later, and the avatars stay. Change the three values and update the stack, which adds the new key. The old one works until it is deleted:

```bash
docker exec trainfyre-garage-1 /garage key list
docker exec trainfyre-garage-1 /garage key delete --yes <old access key>
```

### Deployment with Portainer

With [Portainer](https://docs.portainer.io/) on the server, the application updates by itself with each release. It was tested with Portainer CE 2.45.3; since 2.44, the polling is configured in the source and not in the stack.

1. In **App Delivery > Sources**, add the Git repository `https://github.com/codeurjc-students/2026-TrainFyre`, without authentication. Turn on **Enable polling** with an interval of `5m`. Without it, nothing is updated.
2. In **Stacks > Add stack**, choose the name `trainfyre` and the build method **Repository**, with that source, the reference `refs/tags/production` and the Compose path `docker/docker-compose.yml`.
3. Add the [variables](#configuration) of the server, at least `DOMAIN`, `DB_PASSWORD`, `TRAINFYRE_ADMIN_EMAIL`, `TRAINFYRE_ADMIN_PASSWORD`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and the [keys of the storage](#keys-of-the-storage): `GARAGE_DEFAULT_ACCESS_KEY`, `GARAGE_DEFAULT_SECRET_KEY` and `GARAGE_RPC_SECRET`. Without them it uses the ones of this repository, which are public. **Do not add `IMAGE_TAG`**: it would fix the version, and the tag would no longer update it.
4. Deploy it, and check it as in [Check it](#4-check-it).

#### Convert a stack that already exists

A stack written in the editor of Portainer, or started with `scripts/deploy.sh`, cannot be changed to follow Git: it is removed and created again. The data is in the volumes, which stay as long as nobody deletes them.

1. Save a copy of the database outside Docker:
   ```bash
   docker exec trainfyre-db-1 pg_dump -U trainfyre -Fc trainfyre > trainfyre.dump
   ```
2. Copy the variables of the stack (**Editor > Environment variables > Advanced mode**), and any value that was changed in its Compose file. `DB_PASSWORD` has to be the same: PostgreSQL only reads it when it creates the database.
3. Remove the stack **without removing its volumes**. With `scripts/deploy.sh`, it is `docker compose -p trainfyre down`, without `-v`.
4. Check that `docker volume ls` still shows `trainfyre_db-data`, `trainfyre_garage-data`, `trainfyre_garage-metadata`, `trainfyre_jwt-keys` and `trainfyre_proxy-data`.
5. Create the stack as above, with **the same name**, `trainfyre`, because it is part of the name of the volumes, and with the saved variables except `IMAGE_TAG`.

#### If an update fails

The new container replaces the old one before the copy of the database ends, so if the copy or the new version fails, the page is down until the workflow of the release goes back to the previous version, after five minutes plus the interval of the polling. The reason is in the logs of `db-backup` or `app`, in Portainer.

To go back later to an older version, see [Go back to another version by hand](CI_CD.md#go-back-to-another-version-by-hand).

### Store the incidences in ScyllaDB (optional)

Set `INCIDENCE_STORE=scylla` and `COMPOSE_PROFILES=scylla` in `docker/.env`. It adds a container limited to 1 GB. The incidences are not copied from one storage to the other, but the current ones are imported again within a minute. PostgreSQL is the default because it listed incidences faster on machines of 2, 4 and 8 cores: see the [comparison](TESTING.md#postgresql-or-scylladb-for-the-incidences).

## Configuration

Every variable is optional unless it says otherwise. The template is `docker/.env.example`.

| Variable | Used by | Description |
| --- | --- | --- |
| `DB_PASSWORD` | both | Password of PostgreSQL. Required in development; `trainfyre` by default in the published version, where the database is not reachable from outside Docker. Change it on a server |
| `GARAGE_DEFAULT_ACCESS_KEY`, `GARAGE_DEFAULT_SECRET_KEY`, `GARAGE_DEFAULT_BUCKET`, `GARAGE_RPC_SECRET` | both | Credentials of the avatar storage. The access key is `GK` followed by 24 hexadecimal characters; the secret key and the RPC secret have 64. Required in development. Change them on a server |
| `APP_MEMORY`, `DB_MEMORY` | both, published | Memory limits of the application (`768m`) and the database (`384m`) |
| `DB_SHARED_BUFFERS`, `DB_EFFECTIVE_CACHE_SIZE` | published | Memory that PostgreSQL takes for its own cache (`128MB`), and what it expects to have in total with the cache of the system (`256MB`). With `DB_MEMORY=1g`: `256MB` and `768MB` |
| `DOCKERHUB_USERNAME` | both | DockerHub account that owns the image (`escipion48`) |
| `TRAINFYRE_TLS_PASSWORD` | development | Required. Password of the keystore |
| `TRAINFYRE_SECRETS_DIR` | development | Folder of the keystore and the JWT keys (`../backend/TrainFyre/secrets`, relative to the Compose file) |
| `TRAINFYRE_DATA` | published | `dev` to create the sample accounts in the first start (`master`, without them). Never on a server |
| `IMAGE_TAG` | published | Version of the image, or `latest`. By default, the version of the Compose file. The `main` branch has the next version, which is not published yet |
| `DOMAIN` | published | Domain of the certificate (`localhost`). It can have several names separated by commas, such as `example.com,www.example.com`; then set `TRAINFYRE_PUBLIC_URL` too |
| `HTTP_PORT`, `HTTPS_PORT` | published | Ports of the host (`80` and `443`). Let's Encrypt needs those two |
| `TRAINFYRE_PUBLIC_URL` | published | Official address of the application (`https://<DOMAIN>`), with which the links of the emails, the previews and the sitemap start. Set it if `DOMAIN` is empty or has several names |
| `TRAINFYRE_ADMIN_EMAIL`, `TRAINFYRE_ADMIN_PASSWORD` | published | Administrator created at startup if no account has that email |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | published | SMTP server (Brevo by default). Without a login nobody can confirm an account, and the accounts that are not confirmed are deleted after 24 hours |
| `MAIL_ACCOUNT_EMAILS_PER_DAY` | published | How many confirmation and recovery emails are sent in a day, all the accounts together (`100`). The rest of the quota of the mail provider is for the notices of the incidences: raise it with a bigger plan |
| `TRAINFYRE_BASEMAP_DIR` | published | Folder of the host for the base map, instead of a Docker volume. It is only downloaded again when a version of TrainFyre brings other streets |
| `TRAINFYRE_BACKUP_DIR` | published | Folder of the host for the copies of the database, instead of a Docker volume |
| `S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`, `S3_PATH_STYLE` | published | Another S3-compatible storage for the avatars and the archive of readings instead of Garage |
| `INCIDENCE_STORE`, `COMPOSE_PROFILES` | published | `scylla` in both to store the incidences in ScyllaDB (`postgres`) |
