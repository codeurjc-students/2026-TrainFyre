# Objectives

The goal of the project is to build a web application that shows the status of public transport networks, with their maps, lines and incidences, and that warns the users about the incidences of the lines they follow.

The objectives were defined in Phase 1. This document keeps them and states how far each one has been met in version 0.2:

- **Achieved**: available in version 0.2.
- **Partial**: only a part of the objective is available.

The state of each functionality, in more detail, is in [Detailed functionalities](FUNCTIONALITIES.md).

## Functional objectives

Anyone can consult the status of the network, its incidences and its statistics. Registered users also receive the incidences of their lines by email, and administrators maintain the data of the service.

| User | Objective | State | In version 0.2 |
| --- | --- | --- | --- |
| Anonymous | Register in the application | Achieved | Registration with an email address, which has to be confirmed to receive alerts |
| Anonymous | View public transport status and general system statistics | Achieved | Status of the lines on a geographic map, and statistics of each map and line by day, week, month and year |
| Anonymous | Search for line-related information without requiring authentication | Achieved | Search of maps and lines, and incidence list with filters by map, line, severity, cause, date and text |
| Registered | Log in and log out | Achieved | Sign in with email and password; the session is renewed while the page is used, up to 12 hours, and a forgotten password can be recovered |
| Registered | Manage a personal profile and profile image | Achieved | Change of email address and password, deletion of the account and profile picture |
| Registered | Create and maintain alert subscriptions for lines of interest | Achieved | Subscriptions by line, time window, days of the week and expiration date |
| Registered | Receive notifications related to the relevant alerts | Achieved | An email for each new incidence, or real change of one, that affects a subscription |
| Administrator | Manage main application entities such as maps, lines, and incidents | Achieved | Creation, edition and deletion of maps, lines and incidences |
| Administrator | Access system-level audit and monitoring information | Partial | The statistics of maps and lines are public. Since version 1.0.0 the administrators can see the state of the data sources. There are no figures of the use of the application |
| Administrator | Maintain the data needed for the service operation and quality control | Achieved | Maps, lines and incidences can be corrected by hand, besides the ones imported from the transport operators |

## Technical objectives

TrainFyre is designed as a maintainable and extensible monolithic application with a strong focus on modularization, testability, and domain-driven design.

| Objective | State | In version 0.2 |
| --- | --- | --- |
| Implement a backend with Java and Spring Boot | Achieved | Java 27 and Spring Boot 4.1 |
| Expose a REST API with OpenAPI documentation | Achieved | [REST API](API.md) under `/api/v2`, with its OpenAPI specification and a Postman collection |
| Use a React + TypeScript frontend built with Vite | Achieved | React 19 SPA, served by the backend |
| Persist data with PostgreSQL | Achieved | PostgreSQL 18, with a schema versioned with Liquibase. The avatars are in an S3-compatible storage |
| Apply Hexagonal Architecture and Domain-Driven Design principles | Achieved | Every module follows the [same layers](ARCHITECTURE.md#server-architecture), and the architecture tests check them |
| Use Spring Modulith to enforce modular boundaries | Achieved | The modules communicate through events, and the build fails if a module uses the internal classes of another |
| Implement automated tests at unit, integration, and end-to-end levels | Achieved | Tests of the server and the client at the three levels, with their [known gaps](TESTING.md#known-gaps) |
| Add CI/CD workflows with GitHub Actions | Achieved | [Quality control, publication and deployment](CI_CD.md) of each release |
| Use SonarQube Cloud for code quality analysis | Achieved | Analysis of every pull request and of `main`, which fails if the quality gate does |
| Build a Dockerized environment for reproducible local and deployment setups | Achieved | One image, and a Compose file for [each way of running it](EXECUTION.md#two-ways-to-run-the-application) |

## Objectives added during the development

They were not in the definition of Phase 1, and version 0.2 includes them:

- **Real data**: the maps of EMT Madrid, Metro de Madrid and the *Cercanías* networks of Renfe in all Spain, and the incidences of EMT Madrid and Renfe, are imported from their public GTFS sources.
- **Deployment on a server**: HTTPS with a Let's Encrypt certificate, installation with one command and a copy of the database before each update.
- **Continuous deployment**: publishing a release updates the production server, and the previous version is deployed again if the new one does not work.
- **Security and privacy**: limits to the attempts of the public operations, privacy policy, legal notice, and deletion of every personal data with the account.
- **Small server**: the application was [measured and optimized](OPTIMIZATIONS.md) to work on a machine of 2 cores.

## Next objectives

The objective of version 1.0 is to say how reliable each line is, and not only what is happening now. It is achieved in `main`, with at least one [advanced functionality](FUNCTIONALITIES.md#advanced-functionality) for each type of user, and what was [left out](FUNCTIONALITIES.md#left-out-of-version-10) is explained there. What remains is to check the figures with several weeks of real data, and to publish the version.
