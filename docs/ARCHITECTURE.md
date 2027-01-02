# Architecture

TrainFyre is a web application with a React single-page application (SPA). Spring Boot serves the compiled client and a REST API. The backend persists application records in PostgreSQL and stores user avatars in S3-compatible object storage.

The tests also generate documentation of the modules from the code, which is published with each change of `main` in the [architecture site](https://codeurjc-students.github.io/2026-TrainFyre/).

## Deployment architecture

The Docker Compose deployment publishes HTTP and HTTPS through an HTTPS proxy. The proxy sends requests to the Spring Boot app on the internal Compose network.

```mermaid
flowchart LR
    browser["Browser<br/>React SPA"]
    proxy["proxy<br/>AutoHTTPS"]
    app["app<br/>Spring Boot :8080<br/>SPA + REST API"]
    db[("db<br/>PostgreSQL 18")]
    backup["db-backup<br/>Copy before each update"]
    garage[("garage<br/>S3-compatible storage")]
    keys["jwt-keys<br/>RSA key setup"]
    basemap["basemap<br/>Streets of the map"]
    scylla[("scylla<br/>incidences, optional")]
    smtp["SMTP server"]
    feeds["GTFS and GTFS-Realtime<br/>EMT Madrid, Metro de Madrid, Renfe"]

    browser -- "HTTP / HTTPS" --> proxy
    proxy -- ":8080" --> app
    app -- "JDBC" --> db
    backup -- "pg_dump" --> db
    app -- "S3 API" --> garage
    app -- "SMTP" --> smtp
    app -- "HTTPS" --> feeds
    keys -- "shared read-only volume" --> app
    basemap -- "shared read-only volume" --> app
    app -. "optional, CQL" .-> scylla
```

| Service | Role |
| --- | --- |
| `proxy` | Publishes ports 80 and 443 (TCP and UDP) and forwards requests to `app:8080`. It obtains and renews a Let's Encrypt certificate for `DOMAIN` and uses a self-signed certificate for `localhost`. |
| `app` | Runs the TrainFyre image. It serves the SPA and API, connects to PostgreSQL and S3, and mounts the basemap and JWT keys read-only. |
| `db` | Runs PostgreSQL 18 with a health check. Compose does not publish a host port for it. |
| `db-backup` | Saves a copy of the database before each update, then exits. `app` only starts if it ends well. See [Copies of the database](EXECUTION.md#copies-of-the-database). |
| `garage` | Runs a single-node Garage S3 service for avatars and the [archive of readings](#archive-of-the-readings) by default. Set the `S3_*` variables to use another S3-compatible service. Compose does not publish a host port for Garage. |
| `basemap` | Downloads the streets of the map into a volume the first time, and when a version brings other streets, with the image of the application, then exits. `app` does not wait for it. |
| `jwt-keys` | Generates an RSA key pair if the public key is missing, then exits. It has no network and shares its volume with `app`, which mounts it read-only. |
| `scylla` | Optional storage of the incidences, started only with the Compose profile `scylla`. See [Storage of the incidences](#storage-of-the-incidences). |

The SMTP server and the sources of the transport operators are external services. The maps, their stops and the timetables are read every 12 hours, the incidences every minute and the trains of Renfe every 20 seconds.

Compose keeps persistent data in named volumes for the proxy, JWT keys, base map, PostgreSQL and its copies, ScyllaDB, and Garage metadata and objects. `app` starts after the database is healthy, Garage has started, and `jwt-keys` and `db-backup` have completed.

## REST API

The API is documented with OpenAPI. The specification is stored in [`docs/api/api-docs.yaml`](api/api-docs.yaml) and rendered as HTML:

- [REST API documentation (HTML)](https://raw.githack.com/codeurjc-students/2026-TrainFyre/main/docs/api/api-docs.html)
- [Endpoint reference](API.md)

## Domain model

The database changelog defines the persistent model. Map and line identifiers in incidences are provider and external IDs; the incidence schema does not define a foreign key to the network tables.

```mermaid
classDiagram
    direction LR

    class User {
        UUID id
        email
        password
        password_changed_at
        recovery_token_hash
        registered_at
        email_confirmed
        pending_email
    }
    class UserRole {
        UUID user_id
        role_name
    }
    class AlertSubscription {
        UUID id
        start_time
        end_time
        zone_id
        expiration
    }
    class AlertMap {
        UUID map_id
        provider
        external_id
        name
        timezone
    }
    class AlertLog {
        UUID incidence_id
        UUID user_id
        incidence_version
    }
    class Incidence {
        UUID id
        map_provider
        map_external_id
        line_external_ids
        timestamp
        zone_id
        duration
        open_ended
        name
        summary
        severity
        cause
        ends_at
        last_reported_at
        last_seen_at
        dismissed
        revision
        version
    }
    class Trip {
        provider
        map_external_id
        service_date
        trip_external_id
        line_external_id
        headsign
        departs_at
        calls
        cancelled
        last_position
        detail_kept
        version
    }
    class LineServiceDay {
        provider
        map_external_id
        line_external_id
        service_date
        trips
        hours
        compacted
        version
    }
    class SourceStatus {
        provider
        kind
        last_read_at
        last_error_at
        last_error
        valid_until
    }
    class Stop {
        map_id
        external_id
        station_external_id
        name
        latitude
        longitude
    }
    class Statistic {
        period_start
        map_id
        line_id
        granularity
        target_type
        incidence_count
        duration_metrics
        breakdowns
    }
    class TrackedMap {
        UUID id
        provider
        external_id
        timezone
        active
        lines
    }
    class TransportMap {
        UUID id
        provider
        external_id
        name
        timezone
        bounds
    }
    class Line {
        Long id
        map_id
        external_id
        names
        type
        colors
        geometry
        stop_sequences
    }
    class Avatar {
        <<S3 object>>
        UUID userId
    }

    User "1" *-- "0..*" UserRole
    User "1" *-- "0..*" AlertSubscription
    TransportMap "1" *-- "0..*" Line
    TransportMap "1" -- "0..*" Stop
    User "1" *-- "0..*" AlertLog
    User .. Avatar
```

| Element | Stored in | Notes |
| --- | --- | --- |
| Users and roles | `users`, `user_roles` | User email is unique. |
| Alert subscriptions | `user_alert_subscriptions`, `user_alert_subscription_days`, `user_alert_subscription_lines` | Store the time window, time zone, expiry, selected days, and line IDs. |
| Alert map data | `user_alert_maps`, `user_alert_map_lines` | Stores map and line identifiers and labels used by alerts. |
| Alert log | `user_incidence_alerts` | Keyed by incidence ID, user ID, and incidence version. Deleted with the account. |
| Incidences | `incidence` | Stores source map and line identifiers and the incidence's time, description, severity, and cause. |
| Statistics | `statistic` | Stores aggregate counts and duration metrics with severity, cause, hour, and weekday breakdowns. |
| Tracked maps | `tracked_map` | Stores source IDs, time zone, active state, and line data. |
| Trips | `trip` | One row for each trip and day, with all its stops, their planned and real hours and the forecasts in JSONB. |
| Days of service | `line_service_day` | The trips of a line on a day, without their stops, and then only the summary of each hour. |
| Coverage of the sources | `source_coverage` | The hours of each day in which a source answered, to tell *no incidences* from *no data*. |
| State of the sources | `source_status` | The last good reading and the last error of each source. |
| Network maps, lines and stops | `transport_map`, `line`, `stop` | Lines belong to maps; their geometry and the sequences of their stops are stored as JSONB. |
| Avatars | S3-compatible object storage | Not stored in PostgreSQL; an avatar object is keyed by the user's UUID. |
| Event publications | `event_publication`, `event_publication_archive` | Spring Modulith's event publication registry. |

## Server architecture

The backend is a modular monolith organized with hexagonal architecture (ports and adapters). Business modules use domain, application and infrastructure packages. The `HexagonalArchitectureTest` checks the layer dependencies, keeps domain code free of infrastructure, and checks that modules have no dependency cycles.

```mermaid
flowchart TB
    subgraph infraIn["infrastructure / adapter / in"]
        controllers["Web controllers<br/>Event listeners<br/>Pollers"]
    end
    subgraph application["application"]
        inPorts["port / in<br/>Use cases, commands, queries"]
        services["service<br/>Use case implementations"]
        outPorts["port / out<br/>Persistence, storage, event ports"]
    end
    domain["domain<br/>Aggregates, value objects, rules"]
    subgraph infraOut["infrastructure / adapter / out"]
        adapters["SQL, ScyllaDB, S3, SMTP<br/>and Spring event adapters"]
    end

    controllers --> inPorts
    inPorts -.implemented by.-> services
    services --> outPorts
    services --> domain
    outPorts -.implemented by.-> adapters
```

| Layer | Responsibility |
| --- | --- |
| Inbound adapters (`infrastructure/adapter/in`) | Web controllers receive API requests. Event listeners handle module events, and ingest pollers read data sources. |
| Input ports (`application/port/in`) | Define use cases and their commands and queries. |
| Services (`application/service`) | Implement use cases and use domain objects and output ports. |
| Output ports (`application/port/out`) | Define persistence, storage, mail, and event-publishing operations required by application services. |
| Domain (`domain`) | Holds module rules and domain objects. The architecture test limits its dependencies to JDK, jMolecules, Lombok, Modulith named interfaces, or other domain packages. |
| Outbound adapters (`infrastructure/adapter/out`) | Connect output ports to SQL or ScyllaDB persistence, S3 storage, SMTP, or Spring application events. |

The classes of every module follow those layers. This diagram shows them in `statistics`, with some of its use cases:

```mermaid
classDiagram
    direction TB

    namespace InboundAdapters {
        class IncidenceController
        class StatisticController
    }
    namespace InputPorts {
        class CreateIncidenceUseCase
        class GetAllIncidencesPaginatedUseCase
        class GetStatisticUseCase
    }
    namespace Services {
        class CreateIncidenceService
        class GetAllIncidencesPaginatedService
        class GetStatisticService
    }
    namespace DomainModel {
        class Incidence
        class Statistic
    }
    namespace OutputPorts {
        class IncidenceChangePublisherPort
        class IncidencePort
        class StatisticPort
    }
    namespace OutboundAdapters {
        class SpringIncidenceChangePublisher
        class IncidenceJPARepository
        class ScyllaIncidenceAdapter
        class StatisticJPARepository
    }

    <<interface>> CreateIncidenceUseCase
    <<interface>> GetAllIncidencesPaginatedUseCase
    <<interface>> GetStatisticUseCase
    <<interface>> IncidenceChangePublisherPort
    <<interface>> IncidencePort
    <<interface>> StatisticPort

    IncidenceController --> CreateIncidenceUseCase
    IncidenceController --> GetAllIncidencesPaginatedUseCase
    StatisticController --> GetStatisticUseCase
    CreateIncidenceUseCase <|.. CreateIncidenceService
    GetAllIncidencesPaginatedUseCase <|.. GetAllIncidencesPaginatedService
    GetStatisticUseCase <|.. GetStatisticService
    CreateIncidenceService --> IncidencePort
    CreateIncidenceService --> IncidenceChangePublisherPort
    CreateIncidenceService ..> Incidence
    GetAllIncidencesPaginatedService --> IncidencePort
    GetStatisticService --> StatisticPort
    GetStatisticService ..> Statistic
    IncidenceChangePublisherPort <|.. SpringIncidenceChangePublisher
    IncidencePort <|.. IncidenceJPARepository
    IncidencePort <|.. ScyllaIncidenceAdapter
    StatisticPort <|.. StatisticJPARepository
```

Spring Modulith handles module events and tracks event publications. Modules communicate through Spring application events. Event types exposed across module boundaries are in named event interfaces. Selected listeners use `@ApplicationModuleListener` to process events after the publishing transaction commits.

```mermaid
flowchart LR
    ingest -- "IncidenceReported" --> statistics
    ingest -- "SourceRead<br/>MapTimetableReported" --> statistics
    ingest -- "NetworkMapReported" --> network
    ingest -- "TimetableReported<br/>MapTimetableReported<br/>TripsReported" --> trips
    trips -- "LineServiceDaySynchronized" --> statistics
    network -- "TransportMapSynchronized<br/>TransportMapRemoved" --> statistics
    network -- "TransportMapSynchronized<br/>TransportMapRemoved" --> users
    statistics -- "IncidenceChanged" --> users
    users -- "NotificationRequested" --> notifications
    users -- "UserDeleted" --> images
```

| Module | Contents |
| --- | --- |
| `users` | Accounts, email confirmation, user administration, alert subscriptions, and alerts for affected users. |
| `statistics` | Incidences, aggregate statistics, the days of service of each line with the incidences that affect them, their punctuality and reliability score, and the tracked map data used to calculate them. |
| `network` | Transport maps, lines and stops, including map bounds, line geometry and the main stop sequences of each line. |
| `trips` | The trips of each day: what the timetable plans, where the vehicle is, its delay and its cancellation. It answers the running trips of a line and the next departures of a stop. |
| `images` | User avatar upload, retrieval, and deletion through the S3 storage port. |
| `ingest` | Reads the GTFS and GTFS-Realtime sources, corrects what is particular to each provider, archives the readings, notes the state of each source, and publishes reports to other modules. |
| `notifications` | Sends requested email messages through SMTP. |
| `security` | Stateless JWT authentication, role checks, CORS, JWT signing and verification, and Argon2 password encoding. |
| `common` | Shared value and pagination types, such as `DataSource` and `LineSource`, which identify a map and a line of a provider in every module, the single retry of a write that conflicts with another, plus web configuration for client assets and SPA routes. |

### Changes of the incidences and their alerts

The feeds are read every minute, and most of the times nothing has changed. A rider should only hear about what changes for them, so an `Incidence` has two counters:

| Counter | Grows | Used for |
| --- | --- | --- |
| `version` | With every write | Optimistic locking only |
| `revision` | With every real change: the lines, the text, the severity, the cause, the start or the announced end | `IncidenceChanged` and `user_incidence_alerts` (as `incidence_version`), so each rider is told once about each revision |

Two occurrences are the same when they have the same instant, duration and end, whatever the zone they are written in. When a provider does not say when an incidence ends, the application calculates an end about two hours ahead and moves it while the incidence is in the feed. That occurrence is `openEnded`: moving its end is saved and published, because it decides which alerts it concerns, but it is not a new revision, and the email says that there is no planned end.

### From the sources to the days of service

`ingest` is the only module that knows the providers. What is particular to one of them, such as a wrong value that it repeats or a file without most of its trips, is solved in its mapping (`GtfsTimetableMapping`, `GtfsTripMapping`, `GtfsAlertMapping`), and the other modules receive reports that are valid for any provider.

| Source | Read | EMT Madrid | Metro de Madrid | Renfe |
| --- | --- | --- | --- | --- |
| Maps, lines, paths and stops (GTFS) | Every 12 hours | Yes | Yes, but its file has no trips of line 3, so this line has no stops | Yes |
| Timetables (GTFS) | Every 12 hours | Yes | No: the calendar of its file ended on 2026-05-27 | Yes |
| Incidences (GTFS-Realtime) | Every minute | Yes | Not published | Yes |
| Positions and forecasts of the vehicles (GTFS-Realtime) | Every 20 seconds | Not published | Not published | Yes |

1. **Timetable.** `GtfsStaticMapsPoller` reports the trips of each line for today and the next 7 days. If a day has trips in less than half of the lines of its map, or a day of the calendar is missing, the file is incomplete: the days that it lacks are taken from the last good one that was archived. If the provider changes the ids of its trips, as EMT Madrid, the ones that are equal in everything else are the same trip and count once: its file repeats them on some holidays.
2. **Trips.** `trips` keeps today and tomorrow with every stop. A new timetable only changes the trips that have not left. For the other days `statistics` only receives when each trip leaves and arrives.
3. **Running trains.** `Trip` deduces the real hours from what changes between two readings. An hour only counts if they are 60 seconds apart at most, so an hour that nobody saw is missing instead of being invented. A forecast is only reported when two readings in a row agree.
4. **Delay.** A trip has two. `LiveDelay` is the one of now: the forecast of the provider or, without it, the last one measured, and it expires after 5 minutes. `FinalDelay` is the one at the end: the arrival that was seen, the last forecast or, without both, the last one measured in the last 20 % of the stops.
5. **Closing.** Every hour, `CloseServiceDaysService` publishes how each stored day went. The detail is kept 7 days, or only its own day if the provider says nothing about how its vehicles go, as EMT Madrid.
6. **Days of service.** `LineServiceDay` marks each trip with the highest severity of the incidences that affect it, which is calculated again every hour while the day is open. After 7 days it is compacted into the summary of each hour: trips planned, cancelled, affected and with each delay.

Listeners run after the transaction that publishes, and each module saves its own data. If one fails, the next reading or the next closing publishes the same day again.

### From the days of service to the score

- **Now.** `trips` answers where the vehicles of a line are and what leaves a stop next. `Trip` decides whether it is running, which is its current stop and when it leaves the next time; `Departures`, what a trip alone cannot know, such as that nobody has seen it although others of its line have been.
- **Each day.** `Punctuality` adds the hours of `LineServiceDay` of a line or a map, and has the whole rule: what is on time, how much service was lost, the score and when there is none. Nothing else is stored: a period is added when it is asked for, from its days that are over.
- **In the client.** The impact of an incidence (`model/impact.ts`) and the week of the followed lines (`model/followedLines.ts`) are calculated in the browser with endpoints that already existed, so they add nothing to the server.

The figures are only as good as what the provider publishes. Without the positions of the vehicles there is no punctuality, and then no score.

### Archive of the readings

The history cannot be asked for again, so `ingest` keeps the original readings of the timetables, the positions and the forecasts, compressed, under `feeds/` in the storage of the avatars. A reading is archived after it has been understood, so an error page never replaces a good file, and one that is equal to the last is not stored again.

`FeedRetention` keeps the positions and the forecasts 7 days, and a timetable 8 days after another one replaced it. The current timetable of a provider is never deleted. If the rest take more than 1 GB, the oldest ones are deleted before their time.

### State of the sources

Each reading ends as `Good` or `Failed` (`SourceReading`), and `SourceStatus` remembers the last one of each kind, so an error that is over can still be seen. The error is one of three codes, `UNREACHABLE`, `INVALID` or `INCOMPLETE`, because the text of an exception can have internal details. The readings of the trains are noted with the hour written in their feed, so a source that repeats an old file does not look up to date. Only administrators can [read it](API.md#state-of-the-sources).

### Storage of the incidences

Incidences are needed only until their statistics are generated, so they are not kept for ever:

1. `StatisticsCycleScheduler` runs every hour. `RunStatisticsCycleService` generates the last 7 days of every active map, plus the older days (up to 31) that are missing because the application was stopped, and then compacts weeks, months and years.
2. Only if every map succeeded, it deletes the incidences that ended more than 8 days ago and that their provider has not reported in the last 2 days. Some providers keep publishing notices that ended long ago; deleting those would only create them again with another identifier.
3. An incidence is kept longer if a day of service that it can affect is still open.
4. An incidence of a provider that an administrator deletes is dismissed: it disappears from the application but its row stays, so the next reading does not bring it back. It is deleted 30 days after its provider stops reporting it.

The statistics are always in PostgreSQL. The incidences are reached through `IncidencePort`, which has two adapters, and `IncidenceStoreConfiguration` chooses one when the application starts with `trainfyre.incidences.store` (`INCIDENCE_STORE`):

| Adapter | Uniqueness and versions | Expiry |
| --- | --- | --- |
| `IncidenceJPARepository` (PostgreSQL, default) | Unique constraint and JPA `@Version` | The deletion of the cycle |
| `ScyllaIncidenceAdapter` (ScyllaDB) | Conditional writes (`IF version = ?`) and a table that reserves the external ids | The deletion of the cycle and, as a safeguard, a TTL of 31 days after the end, the same time the cycle can go back |

Both adapters remember the total of incidences for ten seconds, or until the next write, because counting them reads the whole table.

PostgreSQL is the default because it was faster listing incidences, the operation of every visitor, on machines of 2, 4 and 8 cores: see the [comparison](TESTING.md#postgresql-or-scylladb-for-the-incidences).

### Cache of the maps

There are few maps, they change rarely and every visitor reads them, but the geometry of the lines makes them heavy. `MapResponseCacheFilter` answers the public reads of `/api/v2/maps/**` from `MapResponseCache`, which keeps the responses already serialized and compressed (at most 32 MB and 10 minutes). A write through the API, or the event that announces a change of a map, makes that map and the catalogue be forgotten. The responses carry an `ETag` and `Cache-Control: no-cache`, so a browser that already has a map receives an empty `304 Not Modified`.

### Deletion of an account

It cannot be undone, so an open session is not enough: `CurrentPasswordCheck` asks for the password, as for changing the email or the password. The account, its subscriptions and the log of its alerts are rows of PostgreSQL that go together. The picture is in another storage, so `users` publishes `UserDeleted` in the same transaction and `images` deletes the picture after it, with `@ApplicationModuleListener`. If the storage does not answer, the event stays in the publication registry and `AvatarDeletionRetryScheduler` sends it again every hour. Only that kind of event is sent again: repeating an old email would confuse whoever receives it. The accounts that are not confirmed in time are deleted in the same way.

### Database schema

Liquibase creates and updates the schema from `src/main/resources/db/changelog` and Hibernate only validates it. A change set that was released is never edited: every change is a new one in the folder of its version. `DatabaseMigrationIntegrationTest` checks that the change sets and the entities match.

### Security

- Authentication is stateless. The login endpoint issues RS256 JWTs; the security configuration validates requests as a JWT resource server.
- Passwords use Spring Security's Argon2 password encoder. `ConcurrencyLimitedPasswordEncoder` hashes at most one password per core at once, because each one needs 16 MB. When 20 are waiting, the next ones are rejected at once with `503`, so the rest of the application keeps its threads.
- A session is renewed with a token that is still valid, for 12 hours since the sign-in and not after changing the password. The link to recover a password is valid once and for 30 minutes, and only its hash is stored.
- The attempts of the operations that check a password or send an email are [limited](API.md#limits) by account, address and connection.
- Nobody can register as an administrator: the first one is created at startup from `TRAINFYRE_ADMIN_EMAIL` and `TRAINFYRE_ADMIN_PASSWORD`.
- Under `/api/v2`, login, password recovery, registration, email confirmation, and the reads of incidences, maps and statistics listed in `SecurityConfiguration` are public. Incidence and map writes, and the state of the sources, require `ADMIN`; other API routes require authentication.
- The SPA's `Require` component can hide pages based on the session and role, while API access is enforced by the backend.

### Pages of the client

`SpaController` answers the addresses of the client. `ClientPages` writes in `index.html` the title, the description, the preview and the official address of each page, because search engines and the applications where a link is shared do not run JavaScript. `IncidencePageController` does it with the data of the incidence. An address that the client does not have answers `404`, and `robots.txt` and `sitemap.xml` are made from the address of the installation.

Other webs can show only the boxes, whose addresses are listed in `SecurityConfiguration`: every other answer has `X-Frame-Options: DENY`, so that nobody can put the pages that have a session inside theirs. A box is a page of its own, `Box.tsx` instead of `App.tsx`: it has no session and does not download the rest of the client.

## Client architecture

The frontend is a React application written in TypeScript. `BrowserRouter` and `Routes.tsx` resolve URL paths. The API layer uses `fetch` and sends the JWT in the `Authorization` header.

```mermaid
flowchart TB
    pages["pages<br/>Route-level screens"]
    components["components<br/>Reusable interface pieces"]
    hooks["hooks<br/>State and data loading"]
    api["api<br/>HTTP client, session, services"]
    model["model<br/>Types, validation, business rules"]
    backend[("REST API")]

    pages --> components
    pages --> hooks
    pages --> api
    pages --> model
    components --> hooks
    hooks --> api
    api --> model
    api -- "fetch + JWT" --> backend
```

The main modules of each layer, for the home, incidence and statistics pages:

```mermaid
classDiagram
    direction TB

    namespace Pages {
        class Home
        class IncidenceList
        class Statistics
    }
    namespace Components {
        class NetworkStage
        class LinePanel
        class IncidencePanel
        class Freshness
        class StatisticsControls
        class Evolution
    }
    namespace Hooks {
        class useMapCatalog
        class useIncidences
        class useStatistics
        class useResource
    }
    namespace Api {
        class mapCache
        class client
        class statistics
        class http
        class session
    }

    Home --> NetworkStage
    Home --> LinePanel
    Home --> IncidencePanel
    Home --> useMapCatalog
    Home --> useResource
    IncidenceList --> Freshness
    IncidenceList --> useIncidences
    IncidenceList --> useMapCatalog
    Statistics --> StatisticsControls
    Statistics --> Evolution
    Statistics --> useStatistics
    Statistics --> useMapCatalog
    useMapCatalog --> useResource
    useStatistics --> useResource
    useMapCatalog --> mapCache
    useIncidences --> client
    useStatistics --> statistics
    mapCache --> client
    client --> http
    statistics --> http
    http --> session
```

| Layer | Folder | Responsibility |
| --- | --- | --- |
| Pages | `src/pages` | Screens for the home page, access, statistics, incidences, accounts, and administration. `Routes.tsx` maps URL paths to pages. |
| Components | `src/components` | Shared interface elements, including forms, notices, navigation, access guards, and network and statistics views. |
| Hooks | `src/hooks` | Session state, resource loading, avatar and map data, incidences, statistics, and interface state. `useResource` cancels a pending load when its key changes or its component unmounts. |
| API | `src/api` | `http.ts` makes HTTP requests, applies authentication, and maps failures; `client.ts` provides account, avatar, incidence, and map operations; `statistics.ts` provides statistics requests; `session.ts` stores the session in `sessionStorage`. |
| Model | `src/model` | Types, validation, labels, and helpers for dates, incidences, maps, statistics, and subscriptions. |
| Styles and browser helpers | `src/styles`, `src/lib` | Shared CSS and browser-specific helpers. |
