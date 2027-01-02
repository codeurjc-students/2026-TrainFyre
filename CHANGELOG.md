# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Entries are ordered chronologically, with the newest version first.

## [Unreleased]

How reliable each line is, and not only what is happening now. It also brings PostgreSQL 19 and a review of the security and the performance.

### Added

- Reliability score of each map and line, from 0 to 100, for a day, week, month or year, with the punctuality and the service that it comes from. `GET /api/v2/statistics/punctuality` and `/statistics/punctuality/lines`.
- View of a line, with its stops, its running trains and the next departures of each stop. `GET /api/v2/trips/running` and `/trips/departures`.
- Impact of an incidence: which part of its map it affects and which part of the day it lasts.
- *Tu semana* in the account: how the lines of the user's alerts were last week.
- Boxes for other webs, light or dark, with a guide that gives the code to paste (`/insertar`): the state of a line or a map and, of the last week or month, its summary, its incidences, its punctuality and the lines that did worst.
- The statistic of each day of a period, in one request: `GET /api/v2/statistics/days`.
- Page with the state of the data sources for the administrators (`/admin/fuentes`).
- The timetables of EMT Madrid and Renfe, and the running trains of Renfe: their real hours, their delay and their cancellations.
- The trips of each line and day, with the highest severity of the incidences that affect them. After 7 days only the summary of each hour is kept.
- The stops of the maps and the ones where each line stops, in `GET /api/v2/maps/{id}/stops`.
- The state of each source, for the administrators, in `GET /api/v2/sources`.
- An archive of the original timetables, positions and forecasts, of up to 1 GB, in the storage of the profile pictures.
- `./mvnw test -Punit` runs only the unit tests, in parallel in one process.
- `GET /api/v2/maps` accepts `lineId`, once or more, to get only the maps that have any of those lines.
- `MAIL_ACCOUNT_EMAILS_PER_DAY`: how many confirmation and recovery emails are sent in a day, so the rest of the quota is for the alerts.

### Changed

- An incidence that a provider reports as solved ends at that moment, keeps its text, and another informational one says that it is solved.
- The names of the incidences of EMT Madrid no longer say how many lines they affect, also in the emails and in the API.
- If a timetable is incomplete, the last good one is used for the days that it lacks.
- The lines of the alerts and of *Tu semana* are found with one request, instead of downloading the maps until they appear.
- The cycle of the statistics asks once for what is stored: with the real maps, from 2,408 queries to 24.
- The provider of an incidence is stored in lower case, as the one of a map.
- PostgreSQL 19. The first start copies the data of PostgreSQL 18, which is not changed.
- Spring Boot 4.2, TypeScript 7, Node 26, Garage 2.6 and the other libraries in their last version.
- Deleting the account asks for its password. In the API, `DELETE /api/v2/users/{id}` needs `currentPassword`.
- An account can have 20 alerts of 400 lines, and the pictures have to be PNG, JPEG or WebP.
- Signing out closes the session in all the tabs of the browser.
- A notice without a duration is current for six hours, also in `current=true`.
- The riders who look at the same line share its trips for 10 seconds, and the punctuality of a period is remembered for 10 minutes.
- The browser asks whether a map has changed before downloading it again.
- In the published Compose file each container only reaches the ones that it uses, with a read-only disk and without privileges, and the application has its own user in the database, which is not a superuser.
- The images of an exact version and the files of the base map are checked by their content.
- The application and its database leave the processor to the other services of the server when there is not enough for all.
- The stations and destinations of Metro de Madrid are written with accents and not all in capitals: *Gran Vía* instead of `GRAN VIA`.

### Fixed

- An incidence of a provider that an administrator deleted came back with the next reading.
- A notice of Renfe *in force since* a day was stored as if it only lasted that day.
- A notice of EMT Madrid whose dates are the wrong way round was lost. It is now shown from when it is first read until its end.
- The website stayed blank when it was served in a port other than 443, because the rules of the API for other origins also applied to its files.

### Update from version 0.2.2

The data of PostgreSQL 18 is copied to 19 by itself, and the folder of 18 stays in the volume, so the database needs double the space until it is deleted by hand. The stacks that were written in Portainer need the three `GARAGE_*` variables, if they still use the ones of the repository: see [Keys of the storage](docs/EXECUTION.md#keys-of-the-storage). To go back to 0.2.2 later, see [Go back to another version by hand](docs/CI_CD.md#go-back-to-another-version-by-hand).

## [0.2.2] - 2026-12-27

Fixes and improvements found by reviewing the published version page by page, with the real incidences.

### Added

- Recovery of a forgotten password with a link sent by email.
- The session is renewed while the page is used, up to 12 hours, and signing in leads back to the page the user came from.
- Limits to the attempts to sign in and to the emails that can be asked for, by account, address and connection.
- The *Cercanías* networks of Renfe in all Spain, each one with its map, and the streets of the map for all of them.
- Search of a line by its code or name in the alerts and in the statistics.
- Privacy policy (`/privacidad`) and legal notice (`/aviso-legal`).
- Title, description, preview and official address of each page and each incidence, icon of the tab, `robots.txt` and `sitemap.xml`.
- API: `openEnded` in the occurrence of an incidence; `provider`, `mapExternalId` and `current` to filter the list; `/statistics/range`, `/auth/refresh`, `/auth/password-recovery` and `/auth/password-reset`.

### Changed

- Changing the email address or the password asks for the current password.
- API: anyone can read an incidence by its identifier, and a page of the list has 300 at most.
- An informational notice can last several days. It does not count as affected time in the statistics.
- The statistics open on the last day with data, and only draw conclusions when there are enough incidences.
- The alerts that have expired are deleted.
- The addresses that do not exist answer 404.
- The backend tests run in parallel processes.

### Fixed

- Without WebGL, or after publishing a new version, the error of the map replaced the whole home page. Now the diagram of the network takes its place.
- An end calculated by the application was shown as announced, and the dates of another year did not say the year.
- The times were in the time zone of the device, without saying so.
- The home page hid all the incidences of a line except the most serious one, and a page left open was never updated.
- Every visit downloaded all the incidences, and the filter confused EMT Madrid with Metro de Madrid.
- The text of the notices was cut. A single cancelled train was as serious as a line without service, and the solved faults were still listed as faults.
- On phones, *Ver en el mapa* led to a place where the map was out of sight, and the map moved when scrolling the page.
- Two changes of the same notice handled at the same time could send the same alert twice.
- After adding an alert and reloading, the home page forgot the lines of the user.
- Deleting an account left its picture and the log of its alerts. Both are deleted now, also when the storage of the pictures fails at that moment.
- Large text, small phones on their side, links smaller than 44 px and other visual details.

### Update from version 0.2.1

Liquibase updates the database, and the accounts, the subscriptions and the statistics do not change. Whoever is signed in has to do it once more. The texts that were cut are completed in the first minute, so the users subscribed to those lines get one more email about each of those incidences. The service `basemap` downloads the streets of Spain (about 250 MB).

## [0.2.1] - 2026-12-24

Fixes found after running version 0.2.0 on a server with the real incidences, and continuous deployment.

### Added

- Continuous deployment: publishing a release moves the Git tag `production`, which the Portainer of the server follows, and the workflow waits until the server has the new version. Nothing is published if the quality control of that commit did not pass, and if the new version does not work, the previous one is deployed again.
- Copy of the database before each update, made by the Compose file itself. The last five are kept, and the new version does not start if the copy fails.
- `DB_SHARED_BUFFERS` and `DB_EFFECTIVE_CACHE_SIZE`, to give PostgreSQL more memory without editing the Compose file, and `TRAINFYRE_BACKUP_DIR`, to choose where the copies are saved.
- `/actuator/info` answers the version of the application.

### Changed

- The notices of EMT Madrid that repeat the same text for many lines are one incidence with all its lines, instead of one for each line.
- An incidence with many lines shows the first ones and how many are left, in the web client and in the emails.
- An alert email of an incidence without an expected end says so, instead of giving the calculated one.
- `scripts/deploy.sh` no longer saves its own copy in `backups/`. The ones that are already there are not deleted.

### Fixed

- Every incidence was updated every minute without any change, and each update could send the same alert again: the time zone, which the database lost, and the calculated end of the incidences without one counted as changes.
- The dates of the alert emails were in UTC and not in the time zone of the map.
- A Renfe notice for several days kept only one of its periods. Each one is now an incidence.
- The smoke test of the published version failed on the machines that already use port 443 on another address.

### Update from version 0.2.0

The active incidences of EMT Madrid and Renfe are deleted once and imported again in the first minute, so the users subscribed to their lines get one more email about each one that affects them. The accounts, the subscriptions, the maps and the statistics do not change.

## [0.2.0] - 2026-12-22

Second release of the project (Phase 4: intermediate functionality and deployment).

### Added

- Maps and lines as entities, with their colors, bounds and the geographic path of each line, and their administration from the web client.
- Import of the real maps of EMT Madrid, Metro de Madrid and Renfe Cercanías Madrid (GTFS) and of the incidences of EMT Madrid and Renfe (GTFS-Realtime).
- Home page with the current status of the network on a geographic map (MapLibre) over a self-hosted base map.
- Statistics of the incidences by day, week, month and year, for each map and line, and their page in the web client.
- Email alerts to the users subscribed to the affected lines, once for each version of an incidence.
- Confirmation of the email address of an account, valid for 24 hours, and deletion of the accounts that are not confirmed.
- Deployment on a server: the published Compose file has an HTTPS proxy with automatic Let's Encrypt certificates, the avatar storage, health checks, memory limits and log rotation, and works without any previous configuration.
- Streets of the map downloaded automatically the first time the published version starts.
- `scripts/deploy.sh`, which installs and updates the application on a server with one command and saves a copy of the database before each update.
- `TRAINFYRE_DATA=dev`, to try the published version with the sample accounts.
- First administrator created at startup from `TRAINFYRE_ADMIN_EMAIL` and `TRAINFYRE_ADMIN_PASSWORD`.
- Liquibase to create the database schema and update it in later versions without losing data.
- Optional storage of the incidences in ScyllaDB (`INCIDENCE_STORE=scylla`).
- Health endpoint `/actuator/health`.
- Smoke test of the published Compose file in the complete quality workflow, and end-to-end tests of the new functionality.

### Changed

- The API is `/api/v2`: incidences are at `/incidences`, are identified in the URL and reference maps and lines by their provider and external identifiers.
- Users are identified by email instead of username.
- The web client uses browser routes instead of hash routes, and has a new visual design.
- The responses are compressed. The ones of the maps are answered from memory and carry an `ETag`, and the files of the client are cached by the browser for a year.
- The incidences that ended more than 8 days ago are deleted once their statistics are generated and their provider no longer reports them.
- The image is based on Alpine and carries the Spring profile it was built for. The Java heap is limited to half of the memory of the container and returns the memory it does not use.
- The `dev` and published Compose files have their own project name, so they no longer share the database volume.

### Fixed

- The total of incidences was meant to be cached since version 0.1.0, but it was counted on every page.
- Rivers were drawn on the map as blue areas.
- The published Compose file and the development one no longer need a Garage configuration file next to them, so they work when they are run from DockerHub.
- The Compose artifact of DockerHub has the type that Docker Compose requires; the one of version 0.1.0 is rejected with *is not a compose project OCI artifact*.
- Manual builds publish an image and a Compose file that match each other.
- Creating a user or an incidence answers with its URL in the `Location` header, as maps and lines did.
- CORS allows `PATCH`, which the line editor uses from the development server.
- A wave of sign-ins could exhaust the memory of the server: at most one password per core is hashed at once.
- Accessing the avatar of another user answers `403`, and an incidence that does not exist `404`.

### Removed

- `TRAINFYRE_TLS_PASSWORD` and `TRAINFYRE_SECRETS_DIR` in the published version, whose certificate and keys are created automatically.

A database of version 0.1.0 cannot be updated to this version.

## [0.1.0] - 2026-11-14

First release of the project (Phase 3: basic functionality and Docker).

### Added

- Users: registration, sign in with JWT access tokens (RS256, 15 minutes), reading, updating and deleting the own account, and alert subscriptions by line, time window and days of the week.
- Roles `USER` and `ADMIN`, with Spring Security as a stateless OAuth2 resource server and Argon2 password hashing.
- Avatars: upload, download and deletion of the profile picture, stored in an S3-compatible service (AWS SDK; Garage in development).
- Incidences: public paginated list and administrator operations to create, read, update and delete them.
- REST API documented with OpenAPI (`docs/api/api-docs.yaml` and `docs/api/api-docs.html`) and a Postman collection with an example request for every operation.
- Web client: home, registration and sign in, incidence list with filters and pagination, incidence detail and editor, account page with avatar and subscriptions, user administration page, and not-found and error pages.
- Sample data for the `dev` profile: 300 incidences and the accounts `admin`, `dev_alice` and `dev_bob`.
- HTTPS on port 443, with the compiled client served by the backend (`SpaController`).
- Docker packaging: `docker/Dockerfile`, `docker/docker-compose.yml` (published version) and `docker/docker-compose-dev.yml` (development version with PostgreSQL and Garage), configured with environment variables.
- Continuous delivery workflow `publish.yml`: `dev` image and Compose artifact on every push to `main`, versioned image, `latest` and Compose artifact on every GitHub release, and manual builds from any branch or commit.
- Release check that the tag, `pom.xml` and `package.json` versions match.
- Architecture verification with Spring Modulith and jMolecules.
- Tests for the new functionality: server unit, controller, integration and system tests, client unit, component and integration tests, Playwright scenarios, and Gatling load simulations.
- Quality control: JaCoCo coverage for the server, Vitest coverage for the client and a single SonarQube Cloud analysis, executed in the complete quality workflow.
- `TRAINFYRE_SECRETS_DIR` variable to choose the folder of the TLS keystore and JWT keys in the Compose files, and `GARAGE_RPC_SECRET` variable instead of a secret stored in `garage.toml`.
- Continuous integration workflows: `unit-tests.yml` (basic control on feature branches) and `full-tests.yml` (complete control on pull requests to `main`). The complete workflow starts the stack with `docker/docker-compose-dev.yml` and uses ephemeral TLS and JWT credentials.
- Performance: the list of incidences is read with slices and the total count is cached.
- Documentation: features, detailed functionalities, execution, architecture, development guide, quality control, CI/CD and releases, and the AI usage log.
