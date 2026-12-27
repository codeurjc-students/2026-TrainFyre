# Methodology

The project follows an iterative and incremental development methodology. The application is developed in phases, each one with a concrete deliverable and an explicit validation milestone.

## Development phases

| Phase | Description | Initial plan | Start | Delivery |
| --- | --- | --- | --- | --- |
| Phase 1 | Definition of functionalities and screens: [initial functionalities](INITIAL_FUNCTIONALITIES.md) and [analysis](ANALYSIS.md) | 2026-09-15 | 2026-08-09 | 2026-09-09 |
| Phase 2 | Repository, testing and CI: [development guide](DEVELOPMENT.md), [quality control](TESTING.md) and [workflows](CI_CD.md) | 2026-10-15 | 2026-09-13 | 2026-10-08 |
| Phase 3 | Version 0.1 - Basic functionality and Docker | 2026-11-15 | 2026-10-20 | 2026-11-14 |
| Phase 4 | Version 0.2 - Intermediate functionality and deployment | 2026-12-15 | 2026-11-15 | 2026-12-22 |
| Phase 5 | Version 1.0 - Advanced functionality | 2027-01-15 | Pending | 2027-01-22 (planned) |
| Phase 6 | Report of the Bachelor's Thesis | 2027-05-15 | Pending | Pending |
| Phase 7 | Defense | 2027-06-15 | Pending | Pending |

- **Initial plan**: the dates set in Phase 1. They are earlier than the limits of the guide of the tutors for the three versions, which are 2026-12-15, 2027-03-01 and 2027-04-15.
- **Start**: the day when the issues with the detailed work of the phase were created.
- **Delivery**: the day when the GitHub milestone of the phase was closed or, in the phases that end with a version, when its [release](CI_CD.md#releases) was published.

The delivery of version 0.2.0 was moved from 15 to 22 December, and the one of version 1.0.0 is now planned for 22 January. Version 0.2.1, published on 2026-12-24, fixes what was found when running 0.2.0 on a server, and version 0.2.2, published on 2026-12-27, what was found by reviewing the published application page by page.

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
    Basic functionality and Docker     :done, 2026-10-20, 2026-11-14
    Release 0.1.0                      :milestone, done, 2026-11-14, 0d
    section Phase 4
    Intermediate functionality         :done, 2026-11-15, 2026-12-22
    Release 0.2.0                      :milestone, done, 2026-12-22, 0d
    Fixes and continuous deployment    :done, 2026-12-22, 2026-12-24
    Release 0.2.1                      :milestone, done, 2026-12-24, 0d
    Review of the published version    :done, 2026-12-25, 2026-12-27
    Release 0.2.2                      :milestone, done, 2026-12-27, 0d
    section Phase 5
    Release 1.0.0 (planned)            :milestone, 2027-01-22, 0d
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
