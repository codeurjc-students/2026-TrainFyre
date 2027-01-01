---
paths:
  - "backend/**"
---

# Backend

Package root `es.codeurjc.students.trainfyre`. Each module is hexagonal: `domain` → `application/{port/in, port/out, service}` → `infrastructure/adapter/{in, out}`.

| Module | Holds |
| --- | --- |
| `ingest` | Reading of the GTFS and GTFS-Realtime sources, archive of the readings, state of each source |
| `network` | Maps (`TransportMap` aggregate), lines, geometry and stops |
| `trips` | Timetable of today and tomorrow, running trains, live and final delay, departures |
| `statistics` | Incidences, their statistics, days of service, punctuality and score |
| `users`, `images`, `notifications`, `security`, `common` | Accounts and alerts, avatars, email, tokens and roles, shared types |

## Boundaries

- Only `ingest` knows the providers. A condition that exists because of how one of them sends its data, or of what the feeds have today, is solved there and sent as data in its events. The other modules have rules that are right for any provider.
- What cannot be known is not shown: a missing hour, delay or score stays missing, with its reason when there is one, instead of being estimated.
- Look first for a structure that makes a wrong case impossible or trivial (a value object, equality plus a set, a sealed interface) before adding a condition.
- Controllers call input ports with commands and queries, and never a repository. Services depend on output ports. The domain depends only on the JDK, jMolecules and Lombok.
- Modules talk with events or with types exposed in a named interface. `ArchitectureTest` and `HexagonalArchitectureTest` fail the build otherwise.
- Route rules are in `SecurityConfiguration`. Rules of ownership are in the domain and the application (`UserAccessPolicy`, checks in the commands), not in the controllers.

## Facts that the code does not make obvious

- A map has a fixed UUID and a line a generated numeric id. An `Incidence` names them by external ids (`provider`, `mapExternalId`, `lineExternalIds`), and an alert by the numeric id of the line.
- The statistics cycle deletes the incidences once their statistics exist: the statistics are the history.
- An `INFORMATIONAL` incidence can last but never counts as affected time. `openEnded` marks a calculated end that must not be shown.
- `IncidencePort` has a PostgreSQL adapter (default) and a ScyllaDB one (`INCIDENCE_STORE=scylla`) with the same contract.
- Spring AOT fixes the profiles and the `@Conditional` beans when the image is built. What is chosen at run time needs a plain bean that reads a property, as in `IncidenceStoreConfiguration`.
- `SpaController` lists the routes of the client with their metadata and answers 404 to the rest, so a new route of the client is added there too.
- The schema belongs to Liquibase (`src/main/resources/db/changelog`, one folder per version); Hibernate only validates it. A change of an entity needs a new change set, and one that is already in `main` is never edited. `DatabaseMigrationIntegrationTest` checks both.
- The dev profile drops and rebuilds the schema on every start, with 3 accounts. Its maps and incidences come from the real sources.

## Tests

`.claude/skills/tests/SKILL.md` has the conventions: names, parameterized tests, builders and the type of test of each layer. CI separates the tests that need Docker by their suffix, `*IntegrationTest` and `*E2ETest`.
