# Methodology

The project follows an iterative and incremental development methodology. The application is developed in phases, each one with a concrete deliverable and an explicit validation milestone.

## Development phases

| Phase | Description | Deadline | Start | End |
| --- | --- | --- | --- | --- |
| Phase 1 | Definition of functionalities and screens | 2026-09-15 | 2026-08-09 | 2026-09-09 |
| Phase 2 | Repository, testing and CI | 2026-10-15 | 2026-09-13 | 2026-10-08 |
| Phase 3 | Version 0.1 - Basic functionality and Docker | 2026-12-15 | 2026-10-20 | 2026-11-15 |
| Phase 4 | Version 0.2 - Intermediate functionality and deployment | 2027-03-01 | 2026-11-15 | 2026-12-24 |
| Phase 5 | Version 1.0 - Advanced functionality | 2027-04-15 | Pending | Pending |
| Phase 6 | Report of the Bachelor's Thesis | 2027-05-15 | Pending | Pending |
| Phase 7 | Defense | 2027-06-15 | Pending | Pending |

The deadlines are the ones of the guide of the tutors. The start is the day when the issues with the detailed work of the phase were created, and the end, the day when its GitHub milestone was closed or, in Phase 4, when its last release (`0.2.1`) was published. The [releases](CI_CD.md#releases) have their own dates.

```mermaid
gantt
    title Phases of the project
    dateFormat YYYY-MM-DD
    axisFormat %Y-%m

    section Phase 1
    Functionalities and screens        :done, 2026-08-09, 2026-09-09
    section Phase 2
    Repository, testing and CI         :done, 2026-09-13, 2026-10-08
    section Phase 3
    Basic functionality and Docker     :done, 2026-10-20, 2026-11-15
    Release 0.1.0                      :milestone, done, 2026-11-14, 0d
    section Phase 4
    Intermediate functionality         :done, 2026-11-15, 2026-12-22
    Release 0.2.0                      :milestone, done, 2026-12-22, 0d
    Fixes and continuous deployment    :done, 2026-12-22, 2026-12-24
    Release 0.2.1                      :milestone, done, 2026-12-24, 0d
    section Phase 5
    Deadline of version 1.0            :milestone, 2027-04-15, 0d
    section Phase 6
    Deadline of the report             :milestone, 2027-05-15, 0d
    section Phase 7
    Deadline of the defense            :milestone, 2027-06-15, 0d
```

## Working model

The methodology is based on the following principles:

- Requirements are refined progressively as development advances
- Each iteration increases the implemented functionality
- Quality control is included from the early phases of the project
- Testing is considered a core part of development, not a final step
- CI/CD checks must be green before code is merged to the main branch

## Architectural methodology

The application is a modular monolith: one process whose modules have explicit boundaries, so a module could become a service if it were needed.

The main design approaches are:

- Hexagonal architecture: separation of domain logic from infrastructure and external systems
- Domain-Driven Design: aggregates such as `User`, `TransportMap` (with its `Line` entities) and `Incidence`, and value objects with their own rules
- Events between modules: a module tells what happened and the others react, without calling each other. They are listed in [Architecture](ARCHITECTURE.md#server-architecture)
- Test-Driven Development: the tests of the business rules are written before the code that makes them pass

## Collaboration workflow

The repository follows GitHub Flow:

- `main` is the stable branch, and each release is published from it
- Feature branches are created for each functional development task
- Changes are merged through pull requests
- Quality gates run automatically with GitHub Actions

## Project management

The tasks are GitHub issues, grouped in one milestone for each phase and followed in a Kanban board. See [Project tracking](PROJECT_TRACKING.md).
