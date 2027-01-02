# CI/CD and releases

TrainFyre uses GitHub Actions for continuous integration (quality controls) and continuous delivery (publication of Docker images and Compose files in DockerHub). The workflows are in `.github/workflows/`.

| Workflow | File | Trigger | Purpose |
| --- | --- | --- | --- |
| Unit tests | `unit-tests.yml` | Push to any branch except `main` | Basic quality control |
| Full test suite + SonarQube Cloud | `full-tests.yml` | Pull request to `main` and push to `main` | Complete quality control |
| Base map | `basemap.yml` | Manual dispatch, with the name of the new release | Builds the streets of the map |
| Publish Docker artifacts | `publish.yml` | Push to `main`, GitHub release published, manual dispatch | Continuous delivery |

## Continuous integration

### Basic quality control (`unit-tests.yml`)

Runs on every push to a feature or fix branch. Every push keeps its own run, so each commit of a TDD cycle leaves its result.

- **Backend unit tests** (JDK 27): `mvn test` excluding the tests that start the Spring context or use Docker (`*IntegrationTest`, `*E2ETest`, `TrainFyreApplicationTests`). What remains are the domain, command, service and controller tests with mocks, and `ArchitectureTest`.
- **Frontend build and unit tests** (Node.js 26): `npm ci`, `npm run build` (type checking and production build) and `npm run test:unit`.

### Complete quality control (`full-tests.yml`)

Runs when a pull request to `main` is opened or updated (draft pull requests are skipped) and when a change is pushed to `main`. It has these jobs:

1. **Backend**: `mvn verify`, which runs every server test (unit, controller, integration with Testcontainers and system tests with Rest Assured) and generates the JaCoCo report. It also renders the architecture documentation that the tests generate.
2. **Frontend**: builds the client, runs the unit, component and integration tests with coverage, generates ephemeral TLS and JWT credentials, starts the backend, the database and Garage with `docker/docker-compose-dev.yml` (with fixed throwaway values for the `DB_PASSWORD`, `TRAINFYRE_TLS_PASSWORD` and `GARAGE_*` variables), waits until the REST API answers (up to 60 attempts), runs the client - API integration tests and the Playwright tests, and stops the containers.
3. **Production Compose smoke test**: builds the image with the `prod` profile, installs it with `scripts/deploy.sh`, as on a server, and runs `.github/scripts/smoke-test.sh`. It checks HTTPS, the client, the API, the administrator account, that the data and the sessions survive a restart, and that each container has only its networks, its privileges and its database user. Then `.github/scripts/upgrade-test.sh` installs the last release, updates it to the new image, which also takes its data from PostgreSQL 18 to 19, and goes back, writing incidences with both, so a change of the schema that the previous version cannot use is found before it is released. The other jobs only run the `dev` profile, so this is what detects a fault that would only appear in production.
4. **SonarQube Cloud analysis**: runs after the backend and frontend jobs and sends a single analysis with the server and client coverage. It fails if the quality gate does.
5. **Architecture documentation**: only on a push to `main`, publishes the documentation of the first job in GitHub Pages.

To prevent merging when a quality control fails, the jobs of this workflow have to be marked as *required status checks* in the branch protection rules of `main` (Settings > Branches). The workflow cannot enforce this by itself.

The static analysis is part of the complete quality control and not of the basic one.

## Continuous delivery (`publish.yml`)

One workflow and one job publish everything, so that the tag calculation, the build and the publication logic are not duplicated. Two kinds of artifacts are published to DockerHub:

- the **application image**, in the repository `<DOCKERHUB_USERNAME>/trainfyre`;
- the **Docker Compose file** as an OCI artifact (artifact type `application/vnd.docker.compose.project`, pushed with ORAS), in the repository `<DOCKERHUB_USERNAME>/trainfyre-compose`. A separate repository is needed because one registry tag cannot refer to an image manifest and to a Compose artifact at the same time. It must exist in the DockerHub account before the first publication.

| Event | Image tag | Compose artifact tag | Compose file published |
| --- | --- | --- | --- |
| Push to `main` (merge of a branch) | `dev` | `dev` | `docker-compose-dev.yml` |
| GitHub release published | The version of the release (`0.1` becomes `0.1.0`; `0.1.0` stays `0.1.0`) plus `latest` | The tag of the release plus `latest` | `docker-compose.yml` with the image tag replaced by the version |
| Manual dispatch (`workflow_dispatch`) with a branch or tag and an optional commit | `<branch>-<UTC date and time>-<commit>` | The same | `docker-compose-dev.yml` with the image tag of the build |

The workflow needs the repository secrets `DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN`.

The image is built with `docker/Dockerfile`:

1. A Node.js stage compiles the React application.
2. A Maven stage copies the compiled client into `src/main/resources/static`, compiles the server and prepares the Spring AOT output (`-Pnative`). The profile is chosen here with the build argument `AOT_PROFILES`: `prod` for a release and `dev` for the rest.
3. The runtime stage is `eclipse-temurin:27-jre-alpine`, runs with a non-root user (`10001`), has a health check and activates the profile it was built for. The published version listens on HTTP port 8080, behind the HTTPS proxy, and the development one on HTTPS port 443.

On a release, the workflow verifies before publishing that the version of the tag, the `version` in `backend/TrainFyre/pom.xml` and the `version` in `frontend/package.json` are the same, and fails otherwise. After publishing, it checks that Docker Compose accepts the Compose artifact.

### Images of other projects

The tag of an image is only a name, and its owner can put it on another content. In `docker/docker-compose.yml`, the images of an exact version (the proxy, OpenSSL, Garage and ScyllaDB) have also their digest, the SHA-256 of their content, so a server only accepts the one that was tested. To change the version of one, look for its digest and write both:

```bash
docker buildx imagetools inspect dxflrs/garage:v2.6.0 --format '{{.Manifest.Digest}}'
```

PostgreSQL and the images of Java, Maven and Node do not have it: the tags of the first two move to bring security fixes, which a digest would stop. The development version does not have any, to be easier to read and to change.

## Base map (`basemap.yml`)

The streets of the map come from OpenStreetMap, through the daily build of [Protomaps](https://docs.protomaps.com/). Building them takes several minutes and tools that the application does not need, so a workflow does it once and publishes the two files as a GitHub release (`basemap-1`), which the servers download. It is run by hand, when Renfe adds a network or the streets are too old:

1. In **Actions**, run *Base map* with the next name, for example `basemap-2`.
2. Copy the three values of the notes of that release, its name and the SHA-256 of its files, to `scripts/basemap.sh`, which refuses a file with another content. Each server downloads the new files when it is updated to that version.

`scripts/basemap-build` decides what the files hold, so they weigh about 250 MB instead of 885:

- all Spain has a general view (zoom 10), each network with a margin of 30 km has its main streets (zoom 12), and only what is within 10 km of a line, and the region of Madrid, has every street (zoom 14);
- only the layers and the attributes that the map draws are kept, without names or shops. It also reduces by a third to a half what each visitor downloads.

## Continuous deployment

Publishing a release updates the production server. The server runs [Portainer](https://www.portainer.io/), whose stack follows the Git tag `production` of this repository, and the job `deploy` of `publish.yml` moves that tag to each release:

1. The job `quality` checks that the complete quality control passed on the released commit, and waits for it if it is still running. Otherwise, nothing is published. If it was cancelled because another change reached `main`, run it again and then this job.
2. The job `publish` builds and publishes the image. If it fails, the tag does not move and the server stays as it was.
3. The job `deploy` runs `.github/scripts/deploy-production.sh`, which moves the tag to a new commit that only has the folder `docker/` of the release. It is the only one with `contents: write`, and it uses the GitHub environment `production`, which keeps the history of the deployments.
4. Portainer looks at the tag every few minutes. When it moves, it reads `docker/docker-compose.yml` from it, whose default image is the one of the release, saves a copy of the database and starts the new version. The volumes are kept. The page does not answer for about half a minute.
5. The job waits until `<PRODUCTION_URL>/actuator/info` answers the new version. If the page is down for more than five minutes, or it still has another version after 20, **the previous version is deployed again** and the job ends in red.

`PRODUCTION_URL` is a variable of the environment `production`. Without it, the tag is moved but nothing is checked and nothing goes back. The first deployment is not checked either, because there is no previous version.

Going back changes the application and not the database: the changes of the schema stay, and the previous version works with them because the upgrade test checks it. A copy is never restored automatically, because that would delete what the users saved after it.

It is the server that asks, so GitHub has no credentials of the server and Portainer does not have to be open to the Internet. A webhook would deploy a few minutes earlier, but it needs that open port. A tag of its own is used, and not `main` or the last release, because the image must exist before the server looks for it, and because going back is only moving the tag.

How to connect the server is explained in [Execution](EXECUTION.md#deployment-with-portainer).

### Go back to another version by hand

For a fault that is found later, when the workflow has already ended. How depends on the version of PostgreSQL, which is 18 until `0.2.2` and 19 after it.

**From a version with PostgreSQL 19 to 0.2.2.** In Portainer, add `IMAGE_TAG=0.2.2` to the variables of the stack and update it. The previous application works with PostgreSQL 19, so what the users saved after the update is still there. **Remove the variable before the next release**, or the server would stay in 0.2.2.

Do not run again the old deployment in this case: it also brings back PostgreSQL 18, whose data is the one of before the update. Nothing is deleted, but what came later is not seen. The automatic way back does use 18, because it only happens when the new version did not get to work.

**Between two versions with the same PostgreSQL.** In **Actions**, open the run of the previous release and run again its job *Deploy to production*, which deploys and checks that version. GitHub allows it for 30 days. After that, move the tag from a clone of the repository and press **Pull and redeploy** in the stack of Portainer:

```bash
git fetch origin --tags --force
git push --force origin "$(git rev-parse '<version>^{commit}'):refs/tags/production"
```

It works with version 0.2.1 or newer. If the data was damaged, [restore the copy](EXECUTION.md#copies-of-the-database) that was saved before the update.

Version 0.2.2 works on the database of the version being developed, but it does not know two of its changes: it shows again the incidences that an administrator deleted and their provider still reports, and it gives the ones of EMT Madrid their long names back, which sends one email about each one that is followed.

The tag moves, and Git does not update by itself a tag that it already has. To see where it is, `git fetch origin tag production --force`. Then `git log production` lists the deployments, with their versions.

The tag does not have the whole repository because the token of a workflow cannot move a tag to a commit whose workflows are different from the current ones, and those of an older version usually are. It is always a new commit because Portainer ignores a tag that goes back to the last one that it deployed well.

## Versioning and releases

Versions follow `MAJOR.MINOR.PATCH`. A release is published as a GitHub release whose tag is the version.

The version is in these files. After `0.2.2`, `main` keeps that number instead of changing to `1.0.0`, because there may be another version with fixes before it. The number changes when the next release is prepared:

| Version | `backend/TrainFyre/pom.xml` | `frontend/package.json` | `docker/docker-compose.yml` and `docker/.env.example` |
| --- | --- | --- | --- |
| Last release, and `main` until the next one | `0.2.2` | `0.2.2` | image tag `0.2.2` |
| Version 1.0, when it is prepared | `1.0.0` | `1.0.0` | image tag `1.0.0` |

Steps to create a release:

1. Merge the feature branches into `main` through pull requests with the complete quality control passing.
2. In a commit on `main`, set the version of the release in the files of the table, including the `CHANGELOG.md` entry.
3. Create a GitHub release with the tag of the version. The `publish.yml` workflow builds and publishes the image (`0.2.2` and `latest`) and the Compose artifact, and updates the production server.
4. Check in DockerHub that the tags exist.

### Releases

| Version | Date | Contents |
| --- | --- | --- |
| 0.2.2 | 2026-12-27 | Fixes of the review of the published version, recovery of the password, renewed session, limits of attempts, Renfe networks of all Spain, and privacy policy. See [`CHANGELOG.md`](../CHANGELOG.md) |
| 0.2.1 | 2026-12-24 | Fixes of the email alerts and of the incidences of EMT Madrid and Renfe, and continuous deployment with Portainer. See [`CHANGELOG.md`](../CHANGELOG.md) |
| 0.2.0 | 2026-12-22 | Version 0.2: real maps and incidences, geographic map, statistics, email alerts, administration of maps and lines, and deployment on a server with HTTPS. See [`CHANGELOG.md`](../CHANGELOG.md) |
| 0.1.0 | 2026-11-14 | Version 0.1: registration and sign in, user accounts, avatars, alert subscriptions and public and administrative management of incidences. See [`CHANGELOG.md`](../CHANGELOG.md) |


![GitHub Actions runs](images/23-actions.png)
![Image published in DockerHub](images/25-dockerhub.png)

## Running the published version

The instructions to run the application are in [Execution](EXECUTION.md). The published Compose file needs no other files. The development one mounts the TLS keystore and the JWT keys from the folder in `TRAINFYRE_SECRETS_DIR`, which by default is `../backend/TrainFyre/secrets/` (relative to the Compose file, so inside a clone of the repository).
