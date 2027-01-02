# Quality control

This document describes the automated tests and the static analysis applied to TrainFyre. The workflows that run them are described in [CI/CD and releases](CI_CD.md).

## Test types

### Server (`backend/TrainFyre/src/test`)

| Type | Technology | What it verifies | Examples |
| --- | --- | --- | --- |
| Unit | JUnit 5, Mockito | Domain rules, commands and queries, and use case services with their ports replaced by mocks | `IncidenceTest`, `UserTest`, `AlertSubscriptionTest`, `CreateIncidenceServiceTest`, `UpdateUserServiceTest`, `UploadUserAvatarServiceTest`, `TripTest`, `LineServiceDayTest` |
| Controller | Spring MockMvc (`@WebMvcTest`, `@SpringBootTest` with `@MockitoBean`) | HTTP contract of the controllers: status codes, security rules, validation and serialization | `UserControllerIntegrationTest`, `ImageControllerIntegrationTest`, `IncidenceControllerIntegrationTest` |
| Adapter | Mockito (`S3Client`) | The S3 adapter translates the SDK calls and errors | `S3StorageAdapterTest` |
| Integration server - database | `@DataJpaTest`, Testcontainers (PostgreSQL and ScyllaDB) and H2 | Repositories against a database, and that the Liquibase change sets create the schema that the entities expect | `TransportMapJPARepositoryIntegrationTest`, `UserJPARepositoryIntegrationTest`, `ScyllaIncidenceAdapterIntegrationTest`, `DatabaseMigrationIntegrationTest` |
| Integration between modules | `@SpringBootTest`, GreenMail | The events between modules and the emails they end in | `TripsAffectedByIncidencesIntegrationTest`, `IncidenceAlertDeliveryIntegrationTest`, `NetworkMapReportedListenerIntegrationTest`, `StatisticsCycleIntegrationTest` |
| System (E2E) | Rest Assured, `@SpringBootTest` on a random port, Testcontainers (PostgreSQL and MariaDB) and GreenMail | The REST API from the HTTP request to the database and the mail server | `IntermediateFeaturesE2ETest`, `AdvancedFeaturesE2ETest`, `IncidencePostgreE2ETest`, `IncidenceMariaDbE2ETest` |
| Production | Bash and Docker Compose, in CI | The published Compose file: HTTPS, administrator, and data kept after a restart | `.github/scripts/smoke-test.sh` |
| Update and way back | Bash and Docker Compose, in CI | The last release is updated to the new image and works again after going back | `.github/scripts/upgrade-test.sh` |
| Architecture | Spring Modulith, ArchUnit and jMolecules | The module boundaries and the hexagonal rules | `ArchitectureTest`, `HexagonalArchitectureTest`, `JMoleculesArchitectureTest` |
| Security | JUnit | JWT issue and verification round trip | `JwtRoundTripTest` |
| Load | Gatling | Behaviour of the API under load (not part of CI). See `src/test/java/.../load/README.md` | `TrainFyreLoadSimulation` |

The classes run in parallel in several processes, in proportion to the processors of each machine (`forkCount` in `pom.xml`). To use another number: `./mvnw verify -DforkCount=2`. So any two classes can run at the same time, and a new test has to follow these rules:

- No fixed ports. The application uses a random one, and the fake mail server the one of its process (`TestMailServer`).
- A test that needs PostgreSQL imports `PostgresTestConfiguration`, which gives it an empty database in the server that the process shares. It does not start its own container.

On 2027-01-01, with the advanced functionality, the complete quality workflow ran the 4,354 server tests, 3,714 of them without containers: 0 failures, 0 errors and 3 skipped. In version 0.2.2 they were 3,482:

![Complete quality workflow of pull request #135, the last change of code of version 0.2.2](images/20-tests-backend.png)

### Client (`frontend/tests`, `frontend/e2e`)

| Type | Technology | What it verifies | Folder |
| --- | --- | --- | --- |
| Unit | Vitest | Model logic: validation, dates, filters, payloads, avatar rules, configuration | `tests/unit` |
| Component | Vitest, Testing Library, jsdom | Pages and components rendered in a virtual DOM with the HTTP services replaced | `tests/components` |
| Integration client - API | Vitest | The HTTP client (`src/api`) against the contract of the REST API: requests, tokens, pagination and error mapping | `tests/integration` |
| Integration client - real server | Vitest | The same HTTP client against the running server, with its database and its storage of pictures: accounts, sessions, maps, trains and incidences | `tests/server` |
| System (E2E) | Playwright (Chromium) | Complete user journeys in a real browser against the compiled client | `e2e` |

The client has 1,831 unit, component and integration tests (93 files) and 63 end-to-end scenarios. All of them passed on 2027-01-01, in the same workflow.

> **Note on the client tests.** The tests of `tests/integration` and the Playwright scenarios replace the backend: the former mock `fetch` and the latter intercept the requests to the API with `page.route`, so they can also test the errors that a good server does not give. The ones of `tests/server` use the real one, which the quality workflow starts with the development Compose file.

## Traceability between functionalities and tests

The functionalities added in version 0.2:

| Functionality | Server: unit | Server: database or modules | Server: REST API (E2E) | Client: unit and components | Client: API | Client: UI (E2E) |
| --- | --- | --- | --- | --- | --- | --- |
| Maps, lines and geographic map | `TransportMapTest`, `UpdateLineServiceTest`, `MapResponseCacheFilterTest` | `TransportMapJPARepositoryIntegrationTest` | `IntermediateFeaturesE2ETest` | `mapView.test.ts`, `networkMap.test.tsx`, `admin.test.tsx` | `network.test.ts`, `networkWrites.test.ts`, `geometry.test.ts` | *the home page shows the status of the lines...*, *an administrator creates, edits and deletes a map with its lines* |
| Import of maps and incidences | `RenfeAlertMappingTest`, `EmtMadridAlertMappingTest`, `GtfsStaticMapsPollerTest`, `UpsertIncidenceServiceTest` | `NetworkMapReportedListenerIntegrationTest`, `SpringReportPublisherIntegrationTest` | - | - | - | - |
| Statistics | `IncidenceMetricsCalculatorTest`, `RunStatisticsCycleServiceTest` | `StatisticPersistenceIntegrationTest`, `StatisticsCycleIntegrationTest` | `IntermediateFeaturesE2ETest` | `statistics.test.ts`, `statistics.test.tsx` | `statistics.test.ts` | `statistics.spec.ts` |
| Email confirmation | `ConfirmEmailServiceTest`, `ResendEmailConfirmationServiceTest` | `UserJPARepositoryIntegrationTest` | `IntermediateFeaturesE2ETest` | `emailConfirmation.test.tsx` | `emailConfirmation.test.ts` | `emailConfirmation.spec.ts` |
| Email alerts | `NotifyIncidenceServiceTest`, `AlertSubscriptionTest`, `PurgeExpiredAlertsServiceTest` | `AlertLogJPARepositoryIntegrationTest`, `IncidenceAlertDeliveryIntegrationTest` | `IntermediateFeaturesE2ETest` | `payload.test.ts`, `pages.test.tsx`, `lineChoice.test.tsx` | `api.test.ts` | `alerts.spec.ts` |

The import has no interface of its own, so it has no client tests: what it brings is seen through the maps and the incidences.

The advanced functionality, for version 1.0:

| Functionality | Server: unit | Server: modules or API | Client: unit and components | Client: UI (E2E) |
| --- | --- | --- | --- | --- |
| Punctuality and reliability score | `PunctualityTest`, `PunctualityReportTest`, `GetPunctualityServiceTest` | `AdvancedFeaturesE2ETest`, `PunctualityControllerIntegrationTest`, `TripsAffectedByIncidencesIntegrationTest` | `punctuality.test.ts`, `statistics.test.tsx` | `statistics.spec.ts` |
| Stops and running trains of a line | `TripTest`, `GetRunningTripsServiceTest` | `AdvancedFeaturesE2ETest`, `RunningTripControllerIntegrationTest` | `lineStops.test.ts`, `runningTrains.test.ts`, `lineView.test.tsx`, `runningTrips.test.tsx` | `lineView.spec.ts` |
| Next departures | `TripDepartureTest`, `DeparturesTest`, `GetDeparturesServiceTest` | `AdvancedFeaturesE2ETest`, `DepartureControllerIntegrationTest` | `departures.test.ts` | `lineView.spec.ts` |
| Impact of an incidence | - | - | `impact.test.ts`, `incidenceZones.test.tsx` | `incidenceImpact.spec.ts` |
| Reliability of the followed lines | - | - | `followedLines.test.ts`, `yourWeek.test.tsx` | `alerts.spec.ts` |
| State of the data sources | `SourceStatusTest` | `AdvancedFeaturesE2ETest`, `SourceStatusControllerIntegrationTest` | `sources.test.ts`, `sourcesAdmin.test.tsx` | `sources.spec.ts` |

The impact and the followed lines are calculated in the client, so they have no server tests. `tests/server/network.test.ts` also asks the real server for the stops, the trains, the departures and the score of a map.

The review of the security and the performance before version 1.0:

| Change | Server | Client, or deployment |
| --- | --- | --- |
| Answers shared for a while | `SharedAnswersTest`, `GetDeparturesServiceTest`, `GetRunningTripsServiceTest`, `GetPunctualityServiceTest` | - |
| Cache of the maps | `MapResponseCacheFilterTest`, `TransportMapControllerIntegrationTest` | `mapsNotModified.test.ts` |
| Maximum size of the requests, the pictures, the alerts and the files of the operators | `RequestBodyLimitFilterTest`, `ImageControllerIntegrationTest`, `UserTest`, `HttpGtfsFeedReaderTest` | - |
| Format of the pictures | `PictureFormatTest`, `ImageControllerIntegrationTest` | `account.test.ts` |
| Password to delete the account, limits of sign-ins and emails | `DeleteUserServiceTest`, `LoginServiceTest`, `AccountAttemptLimitsTest` | `deleteAccount.spec.ts`, `account.test.ts` |
| Links of the emails, and signing out in all the tabs | - | `emailConfirmation.test.tsx`, `passwordRecovery.test.tsx`, `signOut.test.ts` |
| Notices without a duration | `IncidenceFilterTest`, `IncidencePersistenceIntegrationTest` | `currentIncidences.test.tsx` |
| From PostgreSQL 18 to 19 and back | - | `.github/scripts/upgrade-test.sh` |
| Networks, privileges and database user of each container | - | `.github/scripts/smoke-test.sh` |
| Files of the base map | - | `.github/scripts/basemap-test.sh` |

What the import of the timetables and the trains adds, for version 1.0. It has no interface of its own:

| Change | Server: unit | Server: database, modules or API |
| --- | --- | --- |
| Archive of the readings | `FeedRetentionTest`, `ArchiveFeedServiceTest`, `PurgeFeedArchiveServiceTest` | `S3FeedArchiveAdapterIntegrationTest` |
| A deleted incidence does not come back | `IncidenceTest`, `UpsertIncidenceServiceTest` | `DeleteIncidenceServiceIntegrationTest`, `ScyllaIncidenceAdapterIntegrationTest` |
| Timetables, and files that are incomplete | `GtfsTimetableReaderTest`, `RenfeTimetableMappingTest`, `EmtMadridTimetableMappingTest`, `SynchronizeTripsServiceTest` | `TripPersistenceIntegrationTest` |
| Running trains and their two delays | `TripTest`, `TripProgressTest`, `GtfsRealtimeTripsPollerTest`, `TrackTripsServiceTest` | `SpringReportPublisherIntegrationTest` |
| Closing of the days, and trips affected by an incidence | `CloseServiceDaysServiceTest`, `LineServiceDayTest`, `AssessServiceDaysServiceTest` | `LineServiceDayPersistenceIntegrationTest`, `TripsAffectedByIncidencesIntegrationTest` |
| Stops of the lines | `GtfsStopsTest`, `LineStopsTest`, `TransportMapStopsTest` | `StopPersistenceIntegrationTest`, `MapStopsControllerIntegrationTest` |
| State of the sources | `SourceStatusTest`, `SourceStatusServicesTest` | `SourceStatusPersistenceIntegrationTest`, `SourceStatusControllerIntegrationTest` |

The boxes for other webs are tested in `SecurityConfigurationTest` and `SpaControllerTest` (only the boxes can be shown inside another web), `box.test.ts`, `periodDays.test.ts`, `box.test.tsx`, `incidencesBox.test.tsx`, `periodBoxes.test.tsx` and `boxGuide.test.tsx`, and `boxes.spec.ts`, which opens one inside a page of another site.

What version 0.2.2 fixes and adds:

| Change | Server: unit | Server: database or modules | Client |
| --- | --- | --- | --- |
| Recovery of the password and renewed session | `PasswordTest`, `LinkTokenTest`, `ResetPasswordServiceTest`, `RenewSessionServiceTest` | `UserJPARepositoryIntegrationTest` | `passwordRecovery.spec.ts` |
| Limits of attempts | `AttemptLimitTest`, `AccountAttemptLimitsTest` | `AuthControllerIntegrationTest`, `UserControllerIntegrationTest` | `tooManyAttempts.test.ts` |
| Incidences filtered by the server, and unknown end | `IncidenceFilterTest`, `OccurrenceTest` | `IncidenceControllerIntegrationTest`, `GetAllIncidencesPaginatedServiceIntegrationTest` | `incidenceScope.spec.ts`, `incidenceSearch.spec.ts`, `freshness.spec.ts` |
| Map that fails, and map on phones | - | - | `mapFailure.spec.ts`, `phoneMap.spec.ts` |
| The same alert is never sent twice | `NotifyIncidenceServiceTest` | `AlertLogJPARepositoryIntegrationTest`, `IncidenceAlertDeliveryIntegrationTest` | - |
| Texts of Renfe | `RenfeTextTest`, `RenfeAlertMappingTest` | - | - |
| Titles, previews and addresses of the pages | `SpaControllerTest` | - | `pageTitle.test.ts` |
| Deletion of the picture with the account | `ForgetUserAvatarServiceTest`, `AvatarDeletionRetrySchedulerTest` | `DeletedAccountAvatarIntegrationTest` | `legalPages.spec.ts` (legal pages) |
| Update of the database of an earlier version, with the changes of 0.2.2 | - | `UpgradeFromVersion020IntegrationTest` | - |

What version 0.2.1 fixed and added:

| Change | Server: unit | Server: database or modules | Other |
| --- | --- | --- | --- |
| One incidence for each notice of EMT Madrid and each time window of Renfe | `GtfsRealtimeAlertsPollerTest`, `EmtMadridAlertMappingTest`, `RenfeAlertMappingTest` | `RenfeWindowsStatisticsIntegrationTest` | Client: `network.test.ts` and `home.test.tsx`, an incidence of many lines |
| A single alert for each real change, and incidences without a known end | `OccurrenceTest`, `IncidenceTest`, `UpsertIncidenceServiceTest`, `NotificationAlertMailAdapterTest` | `IncidenceAlertDeliveryIntegrationTest`, `ScyllaIncidenceAdapterIntegrationTest` | - |
| Update of a database of version 0.2.0 | - | `UpgradeFromVersion020IntegrationTest` | `.github/scripts/upgrade-test.sh` |
| Version of the application and copy of the database | - | `IntermediateFeaturesE2ETest` (version) | `.github/scripts/smoke-test.sh` |

The functionalities of version 0.1, whose accounts are identified by email since version 0.2:

| Functionality | Server | Client |
| --- | --- | --- |
| Register and sign in | `CreateUserServiceTest`, `LoginServiceTest`, `UserControllerIntegrationTest`, `JwtRoundTripTest` | `tests/components/pages.test.tsx` (registration), `tests/integration/api.test.ts` (login, 401), E2E *signing up signs in and keeps the session on reload* |
| Manage the account (email, password, delete) | `UpdateUserServiceTest`, `DeleteUserServiceTest`, `UserAccessPolicyTest`, `UserJPARepositoryIntegrationTest` | `tests/components/pages.test.tsx` (account), `deleteAccount.spec.ts`, E2E *an administrator checks their account...* |
| Alert subscriptions | `AlertSubscriptionTest`, `UserTest`, `UpdateUserServiceTest` | `tests/unit/model-extra.test.ts`, `tests/unit/payload.test.ts`, `tests/components/pages.test.tsx` |
| Avatar | `UploadUserAvatarServiceTest`, `FindUserAvatarServiceTest`, `DeleteUserAvatarServiceTest`, `ImageControllerIntegrationTest`, `S3StorageAdapterTest` | `tests/unit/avatar.test.ts`, `tests/integration/avatar.test.ts`, `tests/components/avatar.test.tsx` |
| List, filter and view incidences | `GetAllIncidencesPaginatedServiceTest`, `GetIncidenceByIdServiceTest`, `IncidenceControllerIntegrationTest`, `IncidencePostgreE2ETest` | `tests/integration/api-branches.test.ts` (pagination), `tests/components/pages.test.tsx` (filters and paging), E2E *a visitor browses incidences...* and *shows and recovers from an error loading incidences* |
| Publish, edit and delete incidences (admin) | `CreateIncidenceServiceTest`, `UpdateIncidenceServiceTest`, `DeleteIncidenceServiceTest`, `IncidenceTest`, `IncidencePostgreE2ETest`, `IncidenceMariaDbE2ETest` | `tests/components/pages.test.tsx` (editor), E2E *an administrator... publishes an incidence* |
| Access restricted to administrators | `IncidenceControllerIntegrationTest` | `tests/components/pages.test.tsx` (restricted access), E2E *the administration routes are not accessible without a session* |
| Error and not-found pages | - | `tests/components/smoke.test.tsx` |

### Known gaps

- The Playwright scenarios do not use the real backend (see the note above). The real one is only reached through the HTTP client of the web, in `tests/server`, and with `curl` in the smoke test.
- The adapter of the avatar storage is tested with a mocked client. A real Garage is only used by `tests/server`, which saves, reads and deletes a picture, and by the load tests.
- The deployment with Portainer and the certificate of Let's Encrypt are only tested on the server, because they need a public domain.
- Mutation testing is not used.
- The deletions that need days of real data are only tested with invented dates: the trips and the readings after 7 days, and a dismissed incidence after 30.

## Running the tests

```bash
# Server: unit tests only, in parallel in one process and without coverage (no Docker required)
cd backend/TrainFyre
./mvnw test -Punit

# Server: every test, including Testcontainers (Docker required) and the JaCoCo report
./mvnw verify
```

```bash
cd frontend
npm ci
npm run test:unit          # tests/unit
npm run test:components    # tests/components
npm run test:integration   # tests/integration
npm run test:server        # tests/server, with the development version running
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

Result of the client coverage run in the same workflow, on 2027-01-01:

| Statements | Branches | Functions | Lines |
| --- | --- | --- | --- |
| 99.39 % | 98.94 % | 99.55 % | 99.67 % |

Result of the server on 2027-01-01, measured with JaCoCo in the complete quality workflow:

| Methods | Lines | Branches |
| --- | --- | --- |
| 99.1 % (1938/1955) | 98.9 % (6210/6277) | 96.3 % (2379/2470) |

| Module | Methods | Lines | Branches |
| --- | --- | --- | --- |
| `common` | 100.0 % | 98.3 % | 100.0 % |
| `images` | 97.5 % | 93.5 % | 65.2 % |
| `ingest` | 99.4 % | 98.9 % | 96.3 % |
| `network` | 99.6 % | 99.5 % | 97.0 % |
| `notifications` | 100.0 % | 100.0 % | 100.0 % |
| `security` | 91.8 % | 91.0 % | 83.9 % |
| `statistics` | 99.7 % | 99.8 % | 98.4 % |
| `trips` | 99.5 % | 99.3 % | 97.3 % |
| `users` | 98.7 % | 99.2 % | 96.2 % |

![JaCoCo report of the server, of version 0.2.2](images/21-jacoco.png)

## Load tests

`TrainFyreLoadSimulation` (Gatling) simulates visitors that browse the maps and incidences, users that sign in and administrators that write. Its options are in `backend/TrainFyre/src/test/java/es/codeurjc/students/trainfyre/load/README.md`. It was run before and after the optimizations of version 0.2, on the same computer and with the real maps of EMT, Metro and Renfe. The reasons for each change are in [Optimizations](OPTIMIZATIONS.md).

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

`scripts/compare-incidence-stores.sh` starts the published Compose file on simulated machines of three sizes, whose cores are shared by all the containers, and runs `IncidenceStoreSimulation` with each storage. 32 users repeat one operation without pauses, so the figures are the most each machine can do. Before measuring there is a run that is discarded, and each case is measured three times: 36 measurements, without any failed request.

| Machine | Application | PostgreSQL | ScyllaDB (when used) |
| --- | --- | --- | --- |
| 2 cores | 768 MB | 384 MB, 10 connections | 1 shard, 512 MB |
| 4 cores | 1.5 GB | 1 GB, 15 connections | 2 shards, 2 GB |
| 8 cores | 3 GB | 2 GB, 25 connections | 4 shards, 4 GB |

Operations per second and, in brackets, 95th percentile of the response time. Medians of the three runs:

| Cores | Stored | List, PostgreSQL | List, ScyllaDB | Read by id, PostgreSQL | Read by id, ScyllaDB | Create, PostgreSQL | Create, ScyllaDB |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 2 | 300 | 291 (206 ms) | 113 (454 ms) | 647 (98 ms) | 1,062 (55 ms) | 103 (205 ms) | 130 (156 ms) |
| 2 | 20,000 | 418 (143 ms) | 304 (156 ms) | 857 (77 ms) | 1,126 (51 ms) | 133 (166 ms) | 129 (157 ms) |
| 4 | 300 | 579 (102 ms) | 143 (360 ms) | 1,470 (43 ms) | 1,703 (34 ms) | 219 (93 ms) | 189 (97 ms) |
| 4 | 20,000 | 755 (78 ms) | 507 (93 ms) | 1,480 (42 ms) | 1,834 (31 ms) | 224 (90 ms) | 196 (89 ms) |
| 8 | 300 | 914 (65 ms) | 161 (306 ms) | 2,321 (24 ms) | 2,310 (24 ms) | 409 (44 ms) | 245 (73 ms) |
| 8 | 20,000 | 1,025 (57 ms) | 486 (91 ms) | 2,082 (28 ms) | 2,248 (25 ms) | 385 (49 ms) | 237 (67 ms) |

What the figures say:

- **Listing**, which is what every visitor does, is faster in PostgreSQL in every case, and the distance grows with the cores: with 20,000 incidences it goes from 1.4 times faster on 2 cores to 2.1 on 8.
- **Reading by id** is faster in ScyllaDB on 2 cores (between 1.3 and 1.6 times) and on 4 (1.2 times). On 8 cores they are equal, which suggests that the limit is no longer the storage.
- **Writing** is similar on 2 cores, or somewhat faster in ScyllaDB with 300 incidences, and faster in PostgreSQL from 4 on (1.6 times on 8). Every write of the ScyllaDB adapter is conditional, to keep versions and external identifiers unique, and in both cases PostgreSQL also stores the event of the change.
- With 300 incidences, the list of ScyllaDB got slower in each run (on 8 cores 303, 161 and 99 per second). The probable cause is that deleted rows leave marks that a full read of the table has to skip. TrainFyre deletes incidences continuously and lists them all, so it would be affected.
- With 20,000 incidences PostgreSQL used between 101 and 189 MB of memory. ScyllaDB added between 447 MB and 1.8 GB, and PostgreSQL is still needed for the rest of the data.

| Machine | Decision |
| --- | --- |
| 2 cores | PostgreSQL. ScyllaDB would only win if reading by id were the main operation, and the public client reads the list |
| 4 cores | PostgreSQL |
| 8 cores | PostgreSQL |

Limits of the test: ScyllaDB is a single node in developer mode, so it does not measure what it is designed for, which is spreading the data and tolerating the loss of servers. Gatling ran on the same computer (12 threads), so it may have limited the case of 8 cores. The test measures the adapter of TrainFyre and not only the database.

## Static analysis

The project is analysed with SonarQube Cloud (organization `codeurjc-students`, project `codeurjc-students_2026-TrainFyre`). The configuration is in `sonar-project.properties`. The analysis runs in the full-quality workflow of every pull request to `main` and of every push to `main`, and combines the JaCoCo report of the server with the lcov report of the client. Tests, sample data, assets and generated files are excluded.

The client can also be linted with `oxlint` (`npm run lint`, run manually) and is type-checked with TypeScript (`npm run typecheck`, which is also part of `npm run build` and therefore of both workflows).

The analysis of `main` on 2027-01-01 passed the quality gate, with 98.8 % of coverage, 0.3 % of duplicated lines, no open bugs, vulnerabilities or code smells, and an A in every rating. This was the analysis of the pull request that prepared version 0.2.0:

![SonarQube Cloud analysis of the pull request of version 0.2.0](images/22-sonar.png)

### Size of the code

SonarQube Cloud counts 710 classes, 3,158 functions and 40,629 lines of code, without comments, blank lines or tests, in `main` on 2027-01-01.

Physical lines, including comments and blank lines, on the same day:

| Part | Language | Files | Lines |
| --- | --- | --- | --- |
| Server (`src/main/java`) | Java | 701 | 27,031 |
| Server tests (`src/test/java`) | Java | 431 | 47,679 |
| Client (`src`) | TypeScript / TSX | 183 | 17,394 |
| Client styles (`src`) | CSS | 59 | 3,340 |
| Client tests (`tests`, `e2e`) | TypeScript / TSX | 113 | 21,024 |
