# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

TrainFyre: React 19 + TypeScript SPA served by a Spring Boot 4.1 / Java 27 modular monolith, with PostgreSQL 18 and S3-compatible storage (Garage in dev). It is a Bachelor's Thesis project: the author must understand and own the backend code (see Workflow). For depth, read `docs/` (`ARCHITECTURE.md`, `TESTING.md`, `CI_CD.md`, `API.md`) instead of re-deriving it. The product and its visual system are recorded in `PRODUCT.md` and `DESIGN.md` at the root (see Frontend design).

## Commands

Backend (`cd backend/TrainFyre`, use the wrapper; on Windows `mvnw.cmd`). JDK 27 required; Docker is needed for the Testcontainers tests.

```bash
./mvnw test -Dtest='!*IntegrationTest,!*E2ETest,!TrainFyreApplicationTests' -Dsurefire.failIfNoSpecifiedTests=false   # unit tests, no Docker (same as CI)
./mvnw verify                                  # everything + JaCoCo (target/site/jacoco)
./mvnw test -Dtest=IncidenceTest               # single class (use Class#method for one method)
```

Frontend (`cd frontend`, Node 24): `npm ci`, `npm run dev` (Vite on :5173), `npm run build` (tsc + vite), `npm run typecheck`, `npm run lint` (oxlint), `npm run test:unit | test:components | test:integration | test:coverage | test:e2e` (Playwright needs `npx playwright install chromium`). Single test: `npx vitest run tests/unit/<file>`. Design detector: `.claude/skills/impeccable/scripts/impeccable.cmd detect <dir or url>` (on Windows use the `.cmd` launcher).

Full stack with sample data: `docker compose --env-file docker/.env -f docker/docker-compose-dev.yml up -d --build` (needs `docker/.env` from `.env.example`, certificate and JWT keys; see `docs/EXECUTION.md`). Serves https://localhost; rebuild the image after backend changes. Open it once in the browser to accept the self-signed certificate before using the Vite client.

Published version (`docker/docker-compose.yml`, profile `prod`, HTTPS in the AutoHttps proxy): build it with `docker build -f docker/Dockerfile --build-arg AOT_PROFILES=prod -t escipion48/trainfyre:ci .`, start it with `IMAGE_TAG=ci` and check it with `.github/scripts/smoke-test.sh`. `scripts/deploy.sh` is what installs it on a server (docs/EXECUTION.md). Spring AOT fixes profiles and `@Conditional` beans when the image is built, so whatever must be chosen at run time needs a plain bean that reads a property (see `IncidenceStoreConfiguration`).

## Backend architecture

Package root `es.codeurjc.students.trainfyre`. Modules: `users`, `statistics` (incidences), `network` (maps and lines), `ingest` (GTFS sources), `notifications` (email), `images` (avatars), `security`, `common`. Each module is hexagonal: `domain` → `application/{port/in, port/out, service}` → `infrastructure/adapter/{in/web, out/...}`.

- Controllers call input ports (use cases with command/query objects, CQRS style) and never touch repositories. Services implement use cases and depend on output ports (`UserPort`, `IncidencePort`, `ImagePort`, the network ports). Domain must not depend on Spring/JPA (only jMolecules and Lombok).
- Spring Modulith's `ArchitectureTest` (`ApplicationModules.verify()`) fails the build on cross-module violations. Types shared across modules must be exposed deliberately (e.g. `security` uses a named interface).
- Authorization: route rules in `SecurityConfiguration`; ownership rules (user owns account, avatar owner or ADMIN) live in the application layer (`UserAccessPolicy`, ownership checks in commands), not in controllers.
- The schema belongs to Liquibase (`src/main/resources/db/changelog`, one folder per version; Hibernate only validates). An entity change needs a new change set, and `DatabaseMigrationIntegrationTest` checks both. Never edit a released change set.
- Incidences are deleted by the statistics cycle once their statistics exist. `IncidencePort` has a PostgreSQL adapter (default) and a ScyllaDB one (`INCIDENCE_STORE=scylla`), with the same contract. `MapResponseCacheFilter` caches the public map reads.
- Stateless JWT (RS256, 15 min, renewed with `/auth/refresh` up to 12 h), attempt limits on the operations that check a password or send an email, Argon2id passwords, HTTPS in the proxy (`prod`) or with a PKCS12 keystore (`dev`). API under `/api/v2` (request/response records per module); the OpenAPI spec and Postman collection in `docs/api/` must match the controllers. Map, line, incidence and statistics reads are public; writes are ADMIN. Deleting an account publishes `UserDeleted`, and `images` deletes its avatar (retried every hour).
- Maps and lines are entities (`TransportMap` aggregate with `Line`, fixed UUID for maps, generated numeric id for lines). An `Incidence` references them by external ids (`provider`, `mapExternalId`, `lineExternalIds`); alert subscriptions reference lines by numeric id. An `INFORMATIONAL` incidence can last, but never counts as affected time in the statistics; `openEnded` marks a calculated end that must not be shown.
- Dev seed (`db/changelog/db.changelog-dev.yaml`, `seed/*.sql`): 3 accounts; the fictional maps and incidences are commented out because the real ones are ingested. The schema is dropped and rebuilt on every start.

## Frontend architecture

Layers in `frontend/src`: `pages` → `components` / `hooks` → `api` → `model`. React Router (`BrowserRouter`, `Routes.tsx`; the backend's `SpaController` lists the client routes with their metadata and answers 404 to the rest, so a new route has to be added there too), `fetch` via `api/http.ts` (no HTTP library), no UI library. Styles are CSS Modules (`*.module.css`) over design tokens in `src/styles/tokens.css` and a small global `base.css`; shared utilities in `styles/shared.module.css`. Shared UI lives in `components/ui` (`Button`, `Card`, `Badge`), form pieces in `components` (`Field`, `Form`, `Notice`, `LinePicker`), and the network views in `components/network` (`LinePanel`, `NetworkDiagram`, `SeverityMark`). Pure logic is in `model` (`network.ts`: incidence activity, line status, ordering; `diagram.ts`: the generated lane layout). Map and line data goes through one in-memory cache (`api/mapCache.ts`, 10 min TTL, shared in-flight requests, cleared by `clearMapCache()` on "Actualizar" and on admin map/line writes): metadata pages stream in for the search, a full map is fetched once when chosen, incidences resolve names with `GET /maps/sources/{provider}/{externalId}`, and numeric line ids (subscriptions) are found by a provisional scan of the catalogue until the backend can return a line's map. Never download the whole catalogue; use the hooks in `hooks/useMapCatalog.ts`. `Require` only hides UI; the backend enforces authorization. Incident lists ask the server for one map or only the current ones (`provider`, `mapExternalId`, `current`) and filter by the rest and paginate in the browser. Sessions live in `sessionStorage`. Keep these constraints unless asked to change them.

## Conventions

- Code, comments, commits and docs in English; user-facing UI text in Spanish.
- Commit format (the author commits, not Claude): `type(scope): short description`, with type `feat|fix|test|refactor|docs|ci` and scope the affected layer/module. In TDD commits the description names the business rules covered or implemented, not just the method (e.g. `test(domain): MapMetadata validates name, timezone, country and website`, `feat(domain): DataSource rejects empty or blank provider and externalId`); `refactor` names what was restructured or fixed. Keep it to one line (about 100 characters); if there are many rules, group them by theme. Branches are `<issue>-<slug>`; PRs go to `main` (GitHub Flow).
- Test conventions (naming, parameterization, TestBuilders, test type per layer) live in the `/tests` skill (`.claude/skills/tests`). Backend test suffixes matter: CI separates `*IntegrationTest` and `*E2ETest` (Docker) from unit tests.
- Sonar quality gate (SonarQube Cloud `codeurjc-students_2026-TrainFyre`, runs on PRs to `main`): new code needs A ratings, coverage >= 80%, duplication <= 3%, hotspots reviewed. Internal targets: method complexity < 15, ~30 lines, max 5 parameters; coverage domain 95%, application 90%, infrastructure 80%, controllers 70%.
- Before finishing a task, check the `sonarqube` MCP (`get_project_quality_gate_status`, `search_sonar_issues_in_projects`, with `pullRequest` or `branch`) and fix new issues in code you touched. It needs Docker running (`/mcp` reconnects).

## Workflow

**Backend (TDD, the author implements):** the author writes the class/signature; Claude writes only the red tests via `/tests`, from rules the author gives (ask, never guess rules); the author commits, implements until green; refactors happen together on request. Never write backend production code unless explicitly asked.

**Frontend (more autonomy):** Claude may create, extend and refactor from `docs/api` within the architecture above, using modern maintainable practices. Every change needs tests (Vitest; Playwright if a flow changes) and must pass lint, typecheck and Sonar; keep new and refactored code at 100% coverage. When the author asks, Claude commits and pushes frontend work under the author's identity, with no `Co-Authored-By` trailer.

**Frontend design (Impeccable skill, v4.12.1, installed in `.claude/skills/impeccable`):** visual work goes through `/impeccable`. It reads `PRODUCT.md` (users, positioning, accessibility; confirmed facts only, never invented claims) and `DESIGN.md` + `.impeccable/design.json` (the shipped visual system). The chosen direction contract for the app lives in `.impeccable/surfaces/frontend-src-app-tsx.md` (never copy it into source or the browser). Use it like this:
- A new screen or a visual change: `/impeccable shape <surface>` to plan, build in code (an app screen is Operate mode, always code-led), then `/impeccable critique`, `audit` and `polish` on the result. Narrow fixes: `adapt`, `harden`, `clarify`, `typeset`, `layout`, `animate`.
- After a visual change, update `DESIGN.md` with `/impeccable document` (ask before overwriting) and re-run the detector on the running dev server. The detector hook is local (`.claude/settings.local.json`); turn it on with `/impeccable hooks on`.
- Commit `PRODUCT.md`, `DESIGN.md`, `.impeccable/design.json`, `.impeccable/surfaces/` and `.impeccable/config.json`. The review captures and mocks under `.impeccable/` are working material and ignore themselves.
- Design rules that hold unless the author changes them: orange is the brand flame only and never marks severity; severity is always color + fixed shape + a word, and a line is identified by its code, never by color alone; WCAG 2.2 AA, 44 px targets, mobile first, no horizontal scroll at 320 px; flat surfaces, no shadows; one authored brand-motion moment (the diagram draw-in and mark pop) plus the functional loading pulse of skeletons (soft opacity 1.0 to 0.6, about 1.2 s, shown only after 200 ms), both still under `prefers-reduced-motion`; no eyebrows above headings; UI copy in Spanish and free of developer jargon for riders; do not invent data (the diagram has no stops because the API has none).
- Do not read the shipped agents' definition files before spawning them. Real screenshots come from Playwright with `ignoreHTTPSErrors` against the dev server or https://localhost (the dev certificate is self-signed).

**Docs:** the author updates `docs/`, `CHANGELOG.md` and the OpenAPI/Postman files in bulk at the end of each delivery, so do not edit them as you go unless asked. Do not add entries to `AI_USAGE.md` except when explicitly requested.
