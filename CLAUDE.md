# CLAUDE.md

TrainFyre: React 19 + TypeScript SPA served by a Spring Boot 4.1 / Java 27 modular monolith, with PostgreSQL 18 and S3-compatible storage (Garage in dev). It reads the public GTFS and GTFS-Realtime data of EMT Madrid, Metro de Madrid and Renfe, and shows riders the state, the trains and the reliability of their lines.

It is a Bachelor's Thesis project: the author has to understand and defend every part, so the simplest solution that is right wins over the most complete one.

Where to look before re-deriving something: `docs/ARCHITECTURE.md` (modules, flows, domain model), `docs/FUNCTIONALITIES.md` (what the product promises and what is left out), `docs/API.md`, `docs/TESTING.md`, `docs/CI_CD.md`, `docs/EXECUTION.md`, `PRODUCT.md` and `DESIGN.md`. The rules of each part are in `.claude/rules/backend.md` and `.claude/rules/frontend.md`, and load with its files.

## Commands

Backend (`cd backend/TrainFyre`, with the wrapper; `mvnw.cmd` on Windows). JDK 27; Docker for the Testcontainers tests.

```bash
./mvnw test -Punit                 # unit tests in parallel, no Docker, under a minute
./mvnw test -Dtest=IncidenceTest   # one class (Class#method for one method)
./mvnw verify                      # everything + JaCoCo (target/site/jacoco), several minutes
```

Frontend (`cd frontend`, Node 24): `npm ci`, `npm run dev` (Vite on :5173), `npm run build`, `npm run typecheck`, `npm run lint` (oxlint), `npm run test:unit | test:components | test:integration | test:coverage | test:e2e` (Playwright needs `npx playwright install chromium`). One file: `npx vitest run tests/unit/<file>`.

Full stack in development: `docker compose --env-file docker/.env -f docker/docker-compose-dev.yml up -d --build` (credentials in `docs/EXECUTION.md`). It serves https://localhost with a self-signed certificate; rebuild the image after backend changes.

Published version: `docker build -f docker/Dockerfile --build-arg AOT_PROFILES=prod -t escipion48/trainfyre:ci .`, started with `docker/docker-compose.yml` and `IMAGE_TAG=ci`. `smoke-test.sh`, `upgrade-test.sh` and `deploy.sh` run only in CI or on the server: they act on the Docker project `trainfyre`, which can hold data of the author.

While developing, run the test classes of what changes, and those of the whole module after a change of logic. The complete suite runs in CI with each pull request. Do not run it on the laptop at the same time as a Docker build: the containers time out and tests fail because of the load.

## Language and commits

- Code, comments, commits, issues, pull requests and `docs/` in English. User-facing UI text and the conversation with the author in Spanish.
- Commits: `type(scope): short description`, one line of about 100 characters, with type `feat|fix|test|refactor|docs|ci` and the affected layer or module as scope. The description names the business rule, not only the method: `feat(domain): DataSource rejects empty or blank provider and externalId`. Many rules are grouped by theme.
- Commits and pull requests are the author's: no `Co-Authored-By`, signature or "Generated with" line.

## Way of working

**Who implements.** Until version 1.0.0 Claude implements backend and frontend, tests included, and the author reviews it later. Each delivery therefore leaves a review in Spanish in `.claude/plans/repaso-<topic>.md` (local, never committed or deleted), written for someone who did not follow the work: what it does, why it is built like that, which classes to read first. If the author wants to implement a piece of the backend, they run `/tests` and Claude writes only its red tests.

**TDD.** Write the test of a business rule first and see it fail for the right reason. Commit and push the red test and the implementation separately, so that GitHub shows both runs. Do not invent rules or data: when a rule is not given, ask with a recommendation.

**Agree first** on a new module, dependency, table or feature, on a change of screen (with a mock-up or a proposal), and on any choice that changes what the user sees or what happens to stored data. Say exactly what of the backend is touched. Names, value objects, sealed interfaces and patterns that make the model simpler need no approval, only the reason.

**Pull requests.** One issue, one branch `<issue>-<slug>` and one pull request to `main`, with `## Summary`, `## Changes`, `## Notes`, `Closes #N`, assignee, type label, milestone and board. It is merged with a merge commit when it is up to date with `main`, all its checks are green and SonarQube has no new issues.

**Only the author** publishes versions, changes the version number and touches the server.

**Documents.** `docs/`, `CHANGELOG.md` and the OpenAPI and Postman files are updated together at the end of each delivery, not with each change. `AI_USAGE.md` changes only when the author asks.

## Quality

SonarQube Cloud (`codeurjc-students_2026-TrainFyre`) analyses each pull request: A ratings, coverage of new code >= 80%, duplication <= 3%, hotspots reviewed. Internal targets: complexity of a method < 15, about 30 lines, 5 parameters at most; coverage of 95% in domain, 90% in application, 80% in infrastructure and 70% in controllers, and 100% of the new code of the frontend. The `sonarqube` MCP gives the gate and the issues of a pull request (it needs Docker running).

`docker/.env`, `backend/TrainFyre/secrets/` and `.claude/plans/` stay on the laptop.
