# TrainFyre: A web application for real-time transport alert management

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=coverage)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=reliability_rating)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=security_rating)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=sqale_rating)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Duplicated Lines (%)](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=duplicated_lines_density)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![XERJ Corpus Hub contributor](https://hub.xerj.org/contributors/Escipion48/badge.svg)](https://hub.xerj.org/contributors/Escipion48)

TrainFyre is a web application to consult and manage transport incidents. In version 0.2, anyone can see on a geographic map the current status of EMT Madrid, Metro de Madrid and the *Cercanías* networks of Renfe in all Spain, browse and filter the incidences (which are imported from EMT Madrid and Renfe) and consult statistics by map and line; registered users can manage their account and receive an email when an incidence affects the lines they follow, at the times and days they choose; and administrators can manage incidences, maps and lines. The application is a SPA built with React, a Spring Boot REST API, PostgreSQL and an S3-compatible storage for the avatars, and it runs with Docker.

**Published application**: <https://trainfyre.live>

> [!IMPORTANT]
> Version 0.2 contains the basic and intermediate functionality. The development of the application continues to improve and extend it.

| | |
| --- | --- |
| ![Home page](docs/images/01-home.png) | ![Incidence list](docs/images/02-incidencias-lista.png) |
| Status of the network | Incidence list with filters |
| ![Statistics](docs/images/15-estadisticas.png) | ![Administration of a map](docs/images/17-admin-mapa-lineas.png) |
| Statistics of a map | Administration of maps and lines |

More screenshots, by type of user, in [Features](docs/FEATURES.md).

[Video of version 0.2](https://github.com/codeurjc-students/2026-TrainFyre/releases/download/0.2.0/trainfyre-v0.2.mp4): one-minute walkthrough, in Spanish, of the features by type of user.

## Next versions

Version 1.0, planned for 2027-01-22, says how reliable each line is. Its [advanced functionality](docs/FUNCTIONALITIES.md#advanced-functionality) is already in `main`: reliability score and punctuality, impact of an incidence, running trains and next departures, how the lines of each user were last week, and state of the data sources.

## Documentation index

**Using the application**

- [Features](docs/FEATURES.md): what the application offers, by type of user
- [Detailed functionalities](docs/FUNCTIONALITIES.md): status of every functionality (implemented, partial or pending), and what was left out
- [Execution](docs/EXECUTION.md): how to run the application with Docker, on a computer or on a server

**Development**

- [Development guide](docs/DEVELOPMENT.md): technologies, tools, process and how to run and edit the code
  - [Architecture](docs/ARCHITECTURE.md): deployment, domain model, server and client ([documentation generated from the code](https://codeurjc-students.github.io/2026-TrainFyre/))
  - [REST API](docs/API.md) ([OpenAPI in HTML](https://raw.githack.com/codeurjc-students/2026-TrainFyre/main/docs/api/api-docs.html), [Postman collection](docs/api/TrainFyre.postman_collection.json))
  - [Quality control](docs/TESTING.md): tests, coverage and static analysis
  - [Optimizations](docs/OPTIMIZATIONS.md): what was optimized in version 0.2, why, and the measurements that prove it
  - [CI/CD and releases](docs/CI_CD.md)
- [Changelog](CHANGELOG.md)
- [AI usage log](AI_USAGE.md)

**Start of the project**

- [Objectives](docs/OBJECTIVES.md): functional and technical objectives, and how far each one has been met
- [Methodology](docs/METHODOLOGY.md): phases, with their dates, and way of working
- [Initial functionalities](docs/INITIAL_FUNCTIONALITIES.md): the ones defined in Phase 1
- [Analysis](docs/ANALYSIS.md): screens, entities, permissions, charts, complementary technology and algorithms

**Follow-up and authors**

- [Project tracking](docs/PROJECT_TRACKING.md)
- [Authors](docs/AUTHORS.md)

## Quick start

```bash
docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.2 up -d -y
```

Then open <https://localhost> and accept the local certificate. [Execution](docs/EXECUTION.md) explains how to create an administrator, how to deploy it on a server and how to run the development version with sample accounts.

## Follow-up

- GitHub Project: [TrainFyre GitHub Project](https://github.com/orgs/codeurjc-students/projects/52)
- Blog / news: not defined

## Authors

This application is being developed as part of the Bachelor's Thesis of Pablo Sainz López, student of the Computer Engineering and Computer Systems Engineering degree at ETSII, URJC, under the supervision of Natalia Madrueño Sierro.

## Use of AI tools

The AI tools used in the phases completed or in progress are summarized here.

| Phase | Tool | Use |
| --- | --- | --- |
| 1. Definition of functionalities and screens | OpenAI ChatGPT | Review and improvement of the documentation: objectives, methodology and analysis, including the domain analysis |
| 1. Definition of functionalities and screens | Google Gemini | Research of similar applications and help with the Markdown format |
| 2. Repository, testing and CI | GitHub Copilot | Audit of the repository against the phase requirements and alignment of the documentation with the code |
| 3. Version 0.1 | JetBrains Junie, GitHub Copilot and a local Qwen 3.6 model | TDD pair programming from JetBrains Air: the agent writes the failing test, the student implements the code and both refactor |
| 3. Version 0.1 | Claude | Refactoring of the frontend (chat) and creation and update of the documentation |
| 4. Version 0.2 | Claude Code | TDD pair programming of the backend; repetitive code, deployment, optimizations and most of the frontend, under the decisions and the review of the student; and documentation |
| 4. Version 0.2 | Claude Code | Version 0.2.2: detection and correction of faults, with the decisions taken step by step by the student |
| 4. Version 0.2 | GitHub Copilot CLI | Drafts of the documentation |

The file [AI_USAGE.md](AI_USAGE.md) has detailed information about each use.
