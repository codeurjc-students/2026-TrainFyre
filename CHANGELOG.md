# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Entries are ordered chronologically, with the newest version first.

## [Unreleased]

Changes included in version 0.2.0 (Phase 4: intermediate functionality and deployment). Replace this heading with `## [0.2.0] - <release date>` when the release is published.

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
