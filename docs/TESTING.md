# Quality control

This document describes the automated tests and the static analysis applied to TrainFyre. The workflows that run them are described in [CI/CD and releases](CI_CD.md).

## Test types

### Server (`backend/TrainFyre/src/test`)

| Type | Technology | What it verifies | Examples |
| --- | --- | --- | --- |
| Unit | JUnit 5, Mockito | Domain rules, commands and queries, and use case services with their ports replaced by mocks | `IncidenceTest`, `UserTest`, `AlertSubscriptionTest`, `CreateIncidenceServiceTest`, `UpdateUserServiceTest`, `UploadUserAvatarServiceTest` |
| Controller | Spring MockMvc (`@WebMvcTest`, `@SpringBootTest` with `@MockitoBean`) | HTTP contract of the controllers: status codes, security rules, validation and serialization | `UserControllerIntegrationTest`, `ImageControllerIntegrationTest`, `IncidenceControllerIntegrationTest` |
| Adapter | Mockito (`S3Client`) | The S3 adapter translates the SDK calls and errors | `S3StorageAdapterTest` |
| Integration server - database | `@DataJpaTest`, Testcontainers (PostgreSQL and ScyllaDB) and H2 | Repositories against a database, and that the Liquibase change sets create the schema that the entities expect | `TransportMapJPARepositoryIntegrationTest`, `UserJPARepositoryIntegrationTest`, `ScyllaIncidenceAdapterIntegrationTest`, `DatabaseMigrationIntegrationTest` |
| Integration between modules | `@SpringBootTest`, GreenMail | The events between modules and the emails they end in | `IncidenceAlertDeliveryIntegrationTest`, `NetworkMapReportedListenerIntegrationTest`, `StatisticsCycleIntegrationTest` |
| System (E2E) | Rest Assured, `@SpringBootTest` on a random port, Testcontainers (PostgreSQL and MariaDB) and GreenMail | The REST API from the HTTP request to the database and the mail server | `IntermediateFeaturesE2ETest`, `IncidencePostgreE2ETest`, `IncidenceMariaDbE2ETest` |
| Production | Bash and Docker Compose, in CI | The published Compose file: HTTPS, administrator, and data kept after a restart | `.github/scripts/smoke-test.sh` |
| Architecture | Spring Modulith, ArchUnit and jMolecules | The module boundaries and the hexagonal rules | `ArchitectureTest`, `HexagonalArchitectureTest`, `JMoleculesArchitectureTest` |
| Security | JUnit | JWT issue and verification round trip | `JwtRoundTripTest` |
| Load | Gatling | Behaviour of the API under load (not part of CI). See `src/test/java/.../load/README.md` | `TrainFyreLoadSimulation` |

`./mvnw verify` ran 3,050 server tests on 2026-12-22: 0 failures, 0 errors and 4 skipped.

### Client (`frontend/tests`, `frontend/e2e`)

| Type | Technology | What it verifies | Folder |
| --- | --- | --- | --- |
| Unit | Vitest | Model logic: validation, dates, filters, payloads, avatar rules, configuration | `tests/unit` |
| Component | Vitest, Testing Library, jsdom | Pages and components rendered in a virtual DOM with the HTTP services replaced | `tests/components` |
| Integration client - API | Vitest | The HTTP client (`src/api`) against the contract of the REST API: requests, tokens, pagination and error mapping | `tests/integration` |
| System (E2E) | Playwright (Chromium) | Complete user journeys in a real browser against the compiled client | `e2e` |

The client has 1,209 unit, component and integration tests (62 files) and 31 end-to-end scenarios.

> **Note on the client tests.** The client - API integration tests and the Playwright scenarios replace the backend: the former mock `fetch` and the latter intercept the requests to the API with `page.route`. They verify the contract that the client expects, but they do not start the real backend. The server verifies its side of that contract with the Rest Assured and MockMvc tests.

## Traceability between functionalities and tests

The functionalities added in version 0.2:

| Functionality | Server: unit | Server: database or modules | Server: REST API (E2E) | Client: unit and components | Client: API | Client: UI (E2E) |
| --- | --- | --- | --- | --- | --- | --- |
| Maps, lines and geographic map | `TransportMapTest`, `UpdateLineServiceTest`, `MapResponseCacheFilterTest` | `TransportMapJPARepositoryIntegrationTest` | `IntermediateFeaturesE2ETest` | `mapView.test.ts`, `networkMap.test.tsx`, `admin.test.tsx` | `network.test.ts`, `networkWrites.test.ts`, `geometry.test.ts` | *el inicio muestra el estado de las líneas...*, *un administrador crea, edita y borra un mapa con sus líneas* |
| Import of maps and incidences | `RenfeAlertMappingTest`, `EmtMadridAlertMappingTest`, `GtfsStaticMapsPollerTest`, `UpsertIncidenceServiceTest` | `NetworkMapReportedListenerIntegrationTest`, `SpringIncidenceReportPublisherIntegrationTest` | - | - | - | - |
| Statistics | `IncidenceMetricsCalculatorTest`, `RunStatisticsCycleServiceTest` | `StatisticPersistenceIntegrationTest`, `StatisticsCycleIntegrationTest` | `IntermediateFeaturesE2ETest` | `statistics.test.ts`, `statistics.test.tsx` | `statistics.test.ts` | `statistics.spec.ts` |
| Email confirmation | `ConfirmEmailServiceTest`, `ResendEmailConfirmationServiceTest` | `UserJPARepositoryIntegrationTest` | `IntermediateFeaturesE2ETest` | `emailConfirmation.test.tsx` | `emailConfirmation.test.ts` | `emailConfirmation.spec.ts` |
| Email alerts | `NotifyIncidenceServiceTest`, `AlertSubscriptionTest` | `AlertLogJPARepositoryIntegrationTest`, `IncidenceAlertDeliveryIntegrationTest` | `IntermediateFeaturesE2ETest` | `payload.test.ts`, `pages.test.tsx` | `api.test.ts` | - |

The import has no interface of its own, so it has no client tests: what it brings is seen through the maps and the incidences. The client screens that create an alert are covered by the component tests.

The functionalities of version 0.1:

| Functionality | Server | Client |
| --- | --- | --- |
| Register and sign in | `CreateUserServiceTest`, `LoginServiceTest`, `UserControllerIntegrationTest`, `JwtRoundTripTest` | `tests/components/pages.test.tsx` (registration), `tests/integration/api.test.ts` (login, 401), E2E *el registro inicia sesión y conserva la sesión al recargar* |
| Manage the account (username, password, delete) | `UpdateUserServiceTest`, `DeleteUserServiceTest`, `UserAccessPolicyTest`, `UserJPARepositoryIntegrationTest` | `tests/components/pages.test.tsx` (account), E2E *un administrador consulta su cuenta...* |
| Alert subscriptions | `AlertSubscriptionTest`, `UserTest`, `UpdateUserServiceTest` | `tests/unit/model-extra.test.ts`, `tests/unit/payload.test.ts`, `tests/components/pages.test.tsx` |
| Avatar | `UploadUserAvatarServiceTest`, `FindUserAvatarServiceTest`, `DeleteUserAvatarServiceTest`, `ImageControllerIntegrationTest`, `S3StorageAdapterTest` | `tests/unit/avatar.test.ts`, `tests/integration/avatar.test.ts`, `tests/components/avatar.test.tsx` |
| List, filter and view incidences | `GetAllIncidencesPaginatedServiceTest`, `GetIncidenceByIdServiceTest`, `IncidenceControllerIntegrationTest`, `IncidencePostgreE2ETest` | `tests/integration/api-branches.test.ts` (pagination), `tests/components/pages.test.tsx` (filters and paging), E2E *un visitante consulta incidencias...* and *muestra y recupera un error de carga...* |
| Publish, edit and delete incidences (admin) | `CreateIncidenceServiceTest`, `UpdateIncidenceServiceTest`, `DeleteIncidenceServiceTest`, `IncidenceTest`, `IncidencePostgreE2ETest`, `IncidenceMariaDbE2ETest` | `tests/components/pages.test.tsx` (editor), E2E *un administrador... publica una incidencia* |
| Access restricted to administrators | `IncidenceControllerIntegrationTest` | `tests/components/pages.test.tsx` (restricted access), E2E *las rutas administrativas no son accesibles sin sesión* |
| Error and not-found pages | - | `tests/components/smoke.test.tsx` |

### Known gaps

- The client - API integration and the client E2E tests do not use the real backend (see the note above).
- There is no integration test of the avatar storage against a real S3-compatible service; the adapter is tested with a mocked client. The load tests do upload, read and delete avatars in Garage.
- Mutation testing is not used.

## Running the tests

```bash
# Server: unit tests only (no Docker required)
cd backend/TrainFyre
./mvnw test -Dtest='!*IntegrationTest,!*E2ETest,!TrainFyreApplicationTests' -Dsurefire.failIfNoSpecifiedTests=false

# Server: every test, including Testcontainers (Docker required) and the JaCoCo report
./mvnw verify
```

```bash
cd frontend
npm ci
npm run test:unit          # tests/unit
npm run test:components    # tests/components
npm run test:integration   # tests/integration
npm run test:coverage      # unit + components + integration with coverage
npx playwright install chromium
npm run test:e2e           # Playwright (builds and serves the client)
```

## Statistics and coverage

| | Tool | Report |
| --- | --- | --- |
| Server | JaCoCo (`prepare-agent` and `report` in the Maven build) | `backend/TrainFyre/target/site/jacoco/` after `./mvnw verify` |
| Client | Vitest with the V8 provider | `frontend/coverage/` after `npm run test:coverage` |

The coverage of both parts is sent to SonarQube Cloud in a single analysis (see below).

Result of the client coverage run (`npm run test:coverage`) on 2026-12-22:

| Statements | Branches | Functions | Lines |
| --- | --- | --- | --- |
| 98.57 % | 97.69 % | 98.75 % | 98.95 % |

Result of the server run (`./mvnw verify`) on 2026-12-22, measured with JaCoCo:

| Methods | Lines | Branches |
| --- | --- | --- |
| 98.5 % (1028/1044) | 98.5 % (3752/3808) | 94.2 % (1273/1352) |

| Module | Methods | Lines | Branches |
| --- | --- | --- | --- |
| `common` | 93 % | 93 % | 92 % |
| `images` | 97 % | 93 % | 65 % |
| `ingest` | 99 % | 99 % | 94 % |
| `network` | 100 % | 99 % | 97 % |
| `notifications` | 100 % | 100 % | 100 % |
| `security` | 89 % | 88 % | 59 % |
| `statistics` | 100 % | 100 % | 98 % |
| `users` | 98 % | 99 % | 95 % |

## Load tests

`TrainFyreLoadSimulation` (Gatling) simulates visitors that browse the maps and incidences, users that sign in and administrators that write. Its options are in `backend/TrainFyre/src/test/java/es/codeurjc/students/trainfyre/load/README.md`. It was run before and after the optimizations of version 0.2, on the same computer and with the real maps of EMT, Metro and Renfe.

| | Before | After |
| --- | --- | --- |
| Version | `dev` image before the optimizations | `prod` image, `docker/docker-compose.yml` |
| Processor | 2 cores only for the application | 2 cores shared by the proxy, the application, PostgreSQL and Garage |
| Memory of the application | Without limit | Limited to 768 MB |

Results of the `realistic` profile (about 80 requests per second for 4 minutes) and of `stress` (up to four times that load for 3 minutes):

| | `realistic`, before | `realistic`, after | `stress`, before | `stress`, after |
| --- | --- | --- | --- | --- |
| Failed requests | 56.0 % | 0 % | 90.8 % | 27.1 % |
| Correct responses per second | 31.6 | 84.9 | 11.2 | 99.9 |
| Response time, 50th percentile | 10,006 ms | 13 ms | 10,009 ms | 18 ms |
| Response time, 95th percentile | 26,078 ms | 190 ms | 10,219 ms | 21,778 ms |
| Memory of the application, peak | 4.2 GB | 709 MB | 4.4 GB | 723 MB |

Before, most of the failures were connections that expired after 10 seconds because the server was saturated. The `stress` profile still saturates two cores: it shows the limit, which is about 100 correct responses per second with this mixture of operations. The most expensive operation is now the sign-in, because of the deliberate cost of Argon2.

What changed between the two runs:

- The maps are answered from memory and compressed. The geometry of EMT Madrid went from 1.38 MB, rebuilt from the database for every visitor, to 438 KB.
- The proxy handles the HTTPS connections.
- The passwords are hashed at most one per core at once.
- The heap is limited and returned: after a `stress` run, the application went from 711 MB to 431 MB in one minute. Before, it kept 4.3 GB.

### PostgreSQL or ScyllaDB for the incidences

The same `realistic` load (2 minutes at full rate) with each storage, on two cores shared by all the containers. Response times of the incidence operations, 50th and 95th percentile:

| Operation | PostgreSQL | ScyllaDB |
| --- | --- | --- |
| List (`GET /incidences`, pages of 10 to 300) | 14 ms, 65 ms | 26 ms, 437 ms |
| Get one | 7 ms, 37 ms | 11 ms, 140 ms |
| Create | 25 ms, 60 ms | 49 ms, 177 ms |
| Every request of the test | 12 ms, 147 ms | 15 ms, 303 ms |

PostgreSQL is the default for this reason. ScyllaDB is designed to spread large amounts of data over several servers, and here there are a few hundred incidences on one. Its adapter also reads the whole table to count the incidences of the list, and checks each write with a conditional update. These figures are from a single node in developer mode, so they do not describe ScyllaDB in general.

## Static analysis

The project is analysed with SonarQube Cloud (organization `codeurjc-students`, project `codeurjc-students_2026-TrainFyre`). The configuration is in `sonar-project.properties`. The analysis runs in the full-quality workflow of every pull request to `main` and of every push to `main`, and combines the JaCoCo report of the server with the lcov report of the client. Tests, sample data, assets and generated files are excluded.

The client can also be linted with `oxlint` (`npm run lint`, run manually) and is type-checked with TypeScript (`npm run typecheck`, which is also part of `npm run build` and therefore of both workflows).

![SonarQube Cloud dashboard](images/22-sonar.png)

### Size of the code

Measured on 2026-12-22 (physical lines, including comments and blank lines):

| Part | Language | Files | Lines |
| --- | --- | --- | --- |
| Server (`src/main/java`) | Java | 439 | 16,380 |
| Server tests (`src/test/java`) | Java | 301 | 33,739 |
| Client (`src`) | TypeScript / TSX | 137 | 12,877 |
| Client styles (`src`) | CSS | 47 | 2,794 |
| Client tests (`tests`, `e2e`) | TypeScript / TSX | 72 | 14,866 |
