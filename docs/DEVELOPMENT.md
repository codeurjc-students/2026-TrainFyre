# Development guide

This guide explains how TrainFyre is built and how to work on its code. To only run the application, see [Execution](EXECUTION.md).

- [Introduction](#introduction)
- [Technologies](#technologies)
- [Tools](#tools)
- [Architecture](#architecture)
- [Quality control](#quality-control)
- [Deployment](#deployment)
- [Development process](#development-process)
- [Running and editing the code](#running-and-editing-the-code)

## Introduction

TrainFyre is a web application with a **SPA (single-page application) architecture**. The browser downloads a React application once and, from then on, navigates without reloading the page: every view is rendered on the client and the data are requested to a REST API in JSON format. The application has three parts:

- a **client** (React, TypeScript), which is compiled to static files;
- a **server** (Spring Boot), which exposes the REST API and also serves the static files of the client;
- a **database** (PostgreSQL), plus an S3-compatible **object storage** where the avatars are kept.

| | |
| --- | --- |
| **Type** | SPA with a REST API. Modular monolith on the server |
| **Technologies** | Java 27, Spring Boot 4.2, React 19, TypeScript, PostgreSQL 19, S3 storage (Garage), SMTP, GTFS and GTFS-Realtime sources, ScyllaDB (optional) |
| **Tools** | IntelliJ IDEA, WebStorm, Git and GitHub, Maven, npm and Vite, Docker and Docker Compose, Figma, Postman |
| **Quality control** | JUnit, Mockito, Testcontainers, Rest Assured, Vitest, Playwright, JaCoCo, SonarQube Cloud, Spring Modulith architecture tests |
| **Deployment** | One Docker image with the client and the server, published in DockerHub, plus a Docker Compose file that adds the HTTPS proxy with a Let's Encrypt certificate, PostgreSQL and the avatar storage |
| **Development process** | Iterative and incremental, GitHub Flow, continuous integration, delivery and deployment with GitHub Actions |

## Technologies

Technologies used by the application at run time.

### Server

| Technology | Use in TrainFyre |
| --- | --- |
| [Java 27](https://openjdk.org/) | Language and runtime |
| [Spring Boot 4.2](https://spring.io/projects/spring-boot) | Application framework, embedded web server, configuration |
| [Spring Web MVC](https://docs.spring.io/spring-framework/reference/web/webmvc.html) | REST controllers |
| [Spring Security](https://spring.io/projects/spring-security) | Stateless authentication and authorization with JWT (OAuth2 resource server) and Argon2 password hashing |
| [Spring Data JPA](https://spring.io/projects/spring-data-jpa) and Hibernate | Persistence in PostgreSQL |
| [Liquibase](https://www.liquibase.com/) | Creation and versioned changes of the database schema |
| [Spring Modulith](https://spring.io/projects/spring-modulith) | Verification of the module boundaries and registry of the events between modules |
| [Spring Mail](https://docs.spring.io/spring-boot/reference/io/email.html) | Confirmation and alert emails through SMTP |
| [Spring Boot Actuator](https://docs.spring.io/spring-boot/reference/actuator/index.html) | Health endpoint used by Docker, and version endpoint used to check a deployment |
| [Caffeine](https://github.com/ben-manes/caffeine) | In-memory cache of the map responses and of the [shared answers](ARCHITECTURE.md#answers-shared-for-a-while), and counters of the attempts |
| [gtfs-realtime-bindings](https://github.com/MobilityData/gtfs-realtime-bindings) | Reading of the GTFS-Realtime alerts of EMT Madrid and Renfe, and of the trains of Renfe |
| [jMolecules](https://github.com/xmolecules/jmolecules) | Annotations of the domain-driven design and hexagonal architecture concepts |
| [springdoc-openapi](https://springdoc.org/) | Swagger UI served by the running application |
| [AWS SDK for Java v2 (S3)](https://aws.amazon.com/sdk-for-java/) | Client of the S3-compatible object storage |
| [Lombok](https://projectlombok.org/) | Generation of boilerplate code |
| [PostgreSQL 19](https://www.postgresql.org/) | Relational database |
| [Garage](https://garagehq.deuxfleurs.fr/) | S3-compatible object storage of the avatars and of the archive of readings |
| [ScyllaDB](https://www.scylladb.com/) and its Java driver | Optional storage of the incidences (see [Architecture](ARCHITECTURE.md#storage-of-the-incidences)) |
| [AutoHttps](https://github.com/cruizba/AutoHttps) | HTTPS proxy of the published version, based on Caddy, with automatic Let's Encrypt certificates |

### Client

| Technology | Use in TrainFyre |
| --- | --- |
| [React 19](https://react.dev/) | User interface components |
| [TypeScript](https://www.typescriptlang.org/) | Typed language of the client |
| [Vite](https://vite.dev/) | Development server and production build |
| [React Router](https://reactrouter.com/) | Navigation between pages |
| [MapLibre GL](https://maplibre.org/) and [PMTiles](https://docs.protomaps.com/pmtiles/) | Geographic map drawn from files that the server hosts itself |
| [Fontsource](https://fontsource.org/) variable fonts (Overpass, Atkinson Hyperlegible Next, Inter) | Typography |

The client does not use a UI component library or an HTTP library: styles are written in CSS Modules over the design tokens of `src/styles/tokens.css`, and requests use the browser `fetch` API. The build adds a Content-Security-Policy.

## Tools

| Tool | Use |
| --- | --- |
| [IntelliJ IDEA](https://www.jetbrains.com/idea/) | IDE for the server (Java) |
| [WebStorm](https://www.jetbrains.com/webstorm/) | IDE for the client (TypeScript and React) |
| [JetBrains Air](https://www.jetbrains.com/) | Environment to work with the AI agents, such as Claude Code, in the IDEs (see the [AI usage log](../AI_USAGE.md)) |
| [Git](https://git-scm.com/) and [GitHub](https://github.com/) | Version control and repository hosting |
| [GitHub Issues and Projects](https://docs.github.com/en/issues) | Task management with a Kanban board |
| [GitHub Actions](https://docs.github.com/en/actions) | Continuous integration and delivery |
| [Maven](https://maven.apache.org/) (Maven Wrapper) | Build of the server |
| [Node.js 24](https://nodejs.org/) and [npm](https://www.npmjs.com/) | Build and tests of the client |
| [Docker](https://www.docker.com/) and [Docker Compose](https://docs.docker.com/compose/) | Packaging and local execution |
| [DockerHub](https://hub.docker.com/) | Registry of images and Compose files |
| [ORAS](https://oras.land/) | Publication of the Compose file as an OCI artifact |
| [Testcontainers](https://testcontainers.com/) | PostgreSQL, MariaDB and ScyllaDB containers in the server tests |
| [GreenMail](https://greenmail-mail-test.github.io/greenmail/) and [Mailpit](https://mailpit.axllent.org/) | SMTP servers that catch the emails in the tests and in development |
| [Gatling](https://gatling.io/) | Load tests of the API |
| [SonarQube Cloud](https://sonarcloud.io/) | Static analysis and coverage |
| [Figma](https://www.figma.com/) | Design of the screens (see [Analysis](ANALYSIS.md)) |
| [Postman](https://www.postman.com/) | Calls to the REST API with the [collection](api/TrainFyre.postman_collection.json) |
| [OpenSSL](https://www.openssl.org/) | Creation of the local certificate and the JWT keys |


## Architecture

The architecture is described in a separate document: [Architecture](ARCHITECTURE.md). It contains:

- the deployment architecture,
- the REST API and its [OpenAPI documentation](https://raw.githack.com/codeurjc-students/2026-TrainFyre/main/docs/api/api-docs.html),
- the domain model,
- the server architecture (hexagonal layers and modules),
- the client architecture.

## Quality control

Automated tests, coverage and static analysis are described in [Quality control](TESTING.md). In short:

- the server has unit, controller, integration (Testcontainers), system (Rest Assured) and architecture tests;
- the client has unit, component and integration tests (Vitest) and end-to-end tests (Playwright);
- the coverage of both parts is analysed in SonarQube Cloud.

Code conventions applied in the project: code and comments in English, with user-facing texts of the interface in Spanish; the server follows the hexagonal layering so that controllers never access repositories; and server tests are written together with the code (see the development process below).

## Deployment

TrainFyre is packaged in **one Docker image** that contains the compiled client and the server. The image is built with `docker/Dockerfile` and is published in DockerHub:

- Image: `escipion48/trainfyre` (tags `dev`, a version such as `0.2.2`, and `latest`)
- Compose files as OCI artifacts: `escipion48/trainfyre-compose`

Docker Compose coordinates the containers:

| File | Containers | Use |
| --- | --- | --- |
| `docker/docker-compose.yml` | HTTPS proxy, application (published image), PostgreSQL, Garage, four one-time containers that create the JWT keys, bring the data of PostgreSQL 18, copy the database before an update and download the streets of the map and, optionally, ScyllaDB | Run the published version, on a computer or on a server |
| `docker/docker-compose-dev.yml` | application (built from the sources), PostgreSQL, Garage, Mailpit | Run the development version with sample data |

The configuration is passed with environment variables defined in `docker/.env` (template in `docker/.env.example`). The containers have health checks: the application starts when the database is ready, and the proxy when the application is.

The two versions differ in more than the data, because Spring AOT decides when the image is built which components exist. Each image therefore carries its own Spring profile:

| | Development (`dev`) | Published (`prod`) |
| --- | --- | --- |
| HTTPS | The application, with a self-signed certificate | The proxy, with a Let's Encrypt certificate; the application only answers HTTP inside the Docker network |
| Database | Rebuilt by Liquibase on every start, with sample accounts and statistics | Kept in a volume and updated by Liquibase |
| Administrator | `admin@trainfyre.test` from the sample data | The one of `TRAINFYRE_ADMIN_EMAIL` |
| Emails | Caught by Mailpit | Sent through the configured SMTP server |
| Swagger UI | Yes | No |

### Use of resources

The published Compose file is sized for a small server: together, the containers that keep running, without ScyllaDB, are limited to about 1.4 GB of memory.

- The Java heap takes at most half of the memory of its container (`APP_MEMORY`, 768 MB by default). When the application is idle, G1 collects every 20 seconds and returns the memory it does not need within a minute or two.
- If the memory is exhausted, the process ends and Docker starts it again.
- The logs of each container are limited to three files of 10 MB.
- The application and the database have half of the usual priority for the processor, so they give way to the other services of the server when there is not enough for all.
- Responses are compressed, the files of the client are cached by the browser for a year (their names change with their content) and the maps are answered from memory. See [Optimizations](OPTIMIZATIONS.md) for the reasons and the measurements.

### Deployment on a server

The instructions are in [Execution](EXECUTION.md#deployment-on-a-server). It is a machine reached by SSH, with the database in Docker Compose and its data in a volume of the server. `scripts/deploy.sh` installs and updates it with one command, and the certificate is the one of Let's Encrypt, which the [AutoHttps](https://github.com/cruizba/AutoHttps) container requests and renews. How the images are published is explained in [CI/CD and releases](CI_CD.md).

## Development process

The process is iterative and incremental, follows the principles of the agile manifesto and uses practices of Extreme Programming (small steps, tests written with the code, continuous integration) and Kanban (visual board of tasks). It does not apply Scrum.

### Task management

Every functionality or fix is a GitHub issue, tracked in the [GitHub Project](https://github.com/orgs/codeurjc-students/projects/52) with a Kanban board. See [Project tracking](PROJECT_TRACKING.md).

### Git

The repository follows [GitHub Flow](https://docs.github.com/en/get-started/using-github/github-flow): `main` is the stable branch, work is done in short-lived branches (named after the task, for example `43-add-spring-security`, `feature/frontend` or `fix/sonarqube-coverage-calculation`) and they are merged into `main` through pull requests. Commit messages follow the Conventional Commits style (`feat`, `fix`, `test`, `refactor`, `docs`, `ci`) with the affected layer as scope, and tests are normally committed before the code that makes them pass.

Metrics of the repository measured on 2026-12-27: 1,516 commits in `main`, 56 of them merges, 53 merged pull requests, each one from its own branch, and 81 issues.

### Continuous integration and delivery

The workflows of GitHub Actions are described in [CI/CD and releases](CI_CD.md): a basic control on every push to a feature branch, a complete control with static analysis on pull requests to `main`, and the publication of the Docker artifacts on every merge to `main`, release and manual build.

### Continuous deployment

Publishing a release updates the production server: the workflow moves the Git tag `production`, the Portainer of the server follows it, and the workflow waits until the page answers the new version. It is described in [CI/CD and releases](CI_CD.md#continuous-deployment). A server without Portainer is updated with `scripts/deploy.sh`. The complete quality workflow installs every pull request with that script and the same Compose file, so what runs on the server has been tested before.

### Versioning

Releases and the way versions are set in `pom.xml`, `package.json` and the Compose file are explained in [CI/CD and releases](CI_CD.md#versioning-and-releases).

## Running and editing the code

### Clone the repository

```bash
git clone https://github.com/codeurjc-students/2026-TrainFyre.git
cd 2026-TrainFyre
```

### Project layout

```text
.
├── backend/TrainFyre/        Spring Boot project (pom.xml, mvnw, src/main, src/test)
├── frontend/                 React project (package.json, src, tests, e2e)
├── docker/                   Dockerfile, Compose files, .env.example
├── scripts/                  Installation on a server, download of the base map and comparison of storages
├── docs/                     Documentation and OpenAPI files (docs/api)
├── .github/                  GitHub Actions workflows and their scripts
├── README.md
├── CHANGELOG.md
└── sonar-project.properties
```

### Start the server and the database

The simplest way is Docker Compose, which also starts the object storage. Create the credentials and the `docker/.env` file as explained in [Execution](EXECUTION.md#run-the-development-version) and run:

```bash
docker compose --env-file docker/.env -f docker/docker-compose-dev.yml up -d --build
```

The server is then available at <https://localhost> and loads the sample data. After changing server code, run the command again to rebuild the image.

### Start the client in development mode

Requirements: Node.js 24.

```bash
cd frontend
npm ci
npm run dev
```

The client is served at <http://localhost:5173> and calls the API at the address defined in `frontend/.env` (`VITE_API_BASE_URL`, `https://localhost:443/api/v2` by default). The backend accepts the origin `http://localhost:5173` through CORS. Open <https://localhost> once in the browser and accept the self-signed certificate, otherwise the browser blocks the requests of the client.

Other useful commands:

```bash
npm run build       # type checking and production build
npm run typecheck   # TypeScript only
npm run lint        # oxlint
```

### Change the database schema

Add a change set to `backend/TrainFyre/src/main/resources/db/changelog`, in the folder of the version being developed, and never edit one that was already released: servers have already run it. `DatabaseMigrationIntegrationTest` fails if the change sets and the JPA entities do not match.

### Work with the server code

Requirements: JDK 27 and Docker (the integration and system tests use Testcontainers).

```bash
cd backend/TrainFyre
./mvnw verify        # compile and run every test (on Windows: mvnw.cmd)
./mvnw test -Punit   # only the unit tests, without Docker
```

`ArchitectureTest` writes the Spring Modulith documentation of the modules to `target/spring-modulith-docs`. The one of `main` is published in the [architecture site](https://codeurjc-students.github.io/2026-TrainFyre/).

### Call the REST API

Import the [Postman collection](api/TrainFyre.postman_collection.json) in Postman. It contains an example request for every operation, with sample data, and stores the token after logging in. The operations are listed in [REST API](API.md). With the development version running, Swagger UI is also available at <https://localhost/swagger-ui.html>.

### Run the tests

The commands to run each type of test are in [Quality control](TESTING.md#running-the-tests).

### Create a release

The steps are in [CI/CD and releases](CI_CD.md#versioning-and-releases).
