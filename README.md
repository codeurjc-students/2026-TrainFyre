# TrainFyre: A web application for real-time transport alert management

[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=coverage)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Reliability Rating](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=reliability_rating)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Security Rating](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=security_rating)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Maintainability Rating](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=sqale_rating)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![Duplicated Lines (%)](https://sonarcloud.io/api/project_badges/measure?project=codeurjc-students_2026-TrainFyre&metric=duplicated_lines_density)](https://sonarcloud.io/summary/new_code?id=codeurjc-students_2026-TrainFyre)
[![XERJ Corpus Hub contributor](https://hub.xerj.org/contributors/Escipion48/badge.svg)](https://hub.xerj.org/contributors/Escipion48)

TrainFyre is a web application to consult and manage transport incidents. In version 0.2, anyone can see on a geographic map the current status of EMT Madrid, Metro de Madrid and Renfe Cercanías Madrid, browse and filter the incidences (which are imported from EMT Madrid and Renfe) and consult statistics by map and line; registered users can manage their account and receive an email when an incidence affects the lines they follow, at the times and days they choose; and administrators can manage incidences, maps and lines. The application is a SPA built with React, a Spring Boot REST API, PostgreSQL and an S3-compatible storage for the avatars, and it runs with Docker.

> [!IMPORTANT]
> Version 0.2 contains the basic and intermediate functionality. The development of the application continues to improve and extend it.

| | |
| --- | --- |
| ![Home page](docs/images/01-home.png) | ![Incidence list](docs/images/02-incidencias-lista.png) |
| Status of the network | Incidence list with filters |
| ![Statistics](docs/images/15-estadisticas.png) | ![Administration of a map](docs/images/17-admin-mapa-lineas.png) |
| Statistics of a map | Administration of maps and lines |

More screenshots, by type of user, in [Features of version 0.2](docs/FEATURES.md).

[Video of version 0.1](https://urjc-my.sharepoint.com/:v:/r/personal/p_sainz_2023_alumnos_urjc_es/_layouts/15/stream.aspx?id=%2Fpersonal%2Fp_sainz_2023_alumnos_urjc_es%2FDocuments%2Ftrainfyre-v0.1.mp4&share=cQon4G8NGyZlQ4kpb484d6ZkEgUCgUqj26WeECB1z601JuPvVw&nav=eyJyZWZlcnJhbEluZm8iOnsicmVmZXJyYWxBcHAiOiJPbmVEcml2ZUZvckJ1c2luZXNzIiwicmVmZXJyYWxBcHBQbGF0Zm9ybSI6IldlYiIsInJlZmVycmFsTW9kZSI6InZpZXciLCJyZWZlcnJhbFZpZXciOiJNeUZpbGVzTGlua0NvcHkifX0): one-minute walkthrough of the features by type of user.

## Next versions

Version 1.0 will add the advanced functionality, which is still to be defined, and complete what is partial or pending in the [detailed functionalities](docs/FUNCTIONALITIES.md).

## Documentation index

**Using the application**

- [Features of version 0.2](docs/FEATURES.md): what the application offers, by type of user
- [Detailed functionalities](docs/FUNCTIONALITIES.md): status of every functionality (implemented, partial or pending)
- [Execution](docs/EXECUTION.md): how to run the application with Docker, on a computer or on a server

**Development**

- [Development guide](docs/DEVELOPMENT.md): technologies, tools, process and how to run and edit the code
  - [Architecture](docs/ARCHITECTURE.md): deployment, domain model, server and client
  - [REST API](docs/API.md) ([OpenAPI in HTML](https://raw.githack.com/codeurjc-students/2026-TrainFyre/main/docs/api/api-docs.html), [Postman collection](docs/api/TrainFyre.postman_collection.json))
  - [Quality control](docs/TESTING.md): tests, coverage and static analysis
  - [Optimizations](docs/OPTIMIZATIONS.md): what was optimized in version 0.2, why, and the measurements that prove it
  - [CI/CD and releases](docs/CI_CD.md)
- [Changelog](CHANGELOG.md)
- [AI usage log](docs/AI_USAGE.md)

**Start of the project (Phase 1)**

- [Objectives](docs/OBJECTIVES.md)
- [Methodology](docs/METHODOLOGY.md)
- [Initial functionalities](docs/INITIAL_FUNCTIONALITIES.md)
- [Analysis](docs/ANALYSIS.md): screens, entities, permissions and complementary technology

**Follow-up and authors**

- [Project tracking](docs/PROJECT_TRACKING.md)
- [Authors](docs/AUTHORS.md)

## Quick start

```bash
docker compose -f oci://docker.io/escipion48/trainfyre-compose:0.2.0 up -d -y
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
| 4. Version 0.2 | GitHub Copilot CLI | Drafts of the documentation |

The file [docs/AI_USAGE.md](docs/AI_USAGE.md) has detailed information about each use.
