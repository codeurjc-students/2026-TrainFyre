# Project tracking

This project uses GitHub issues and project boards for task management.

## GitHub Project

- [TrainFyre GitHub Project](https://github.com/orgs/codeurjc-students/projects/52)

  
     ![GitHub Project board](images/24-github-project.png)

## Kanban workflow

The board has four columns:

- **Todo**: the task has not been started
- **In Progress**: it is being worked on
- **In review**: it is being validated
- **Done**: it has been completed

## Task management approach

Each functionality or fix is tracked as a separate issue and linked to the relevant branch, code change, and pull request when applicable. The issues have labels for their type and their status, and are grouped in a [milestone](https://github.com/codeurjc-students/2026-TrainFyre/milestones?state=all) for each phase or release. The dates of the phases are in [Methodology](METHODOLOGY.md#development-phases).

## Follow-up status

The current phase is Phase 5 (version 1.0 - advanced functionality), whose release `1.0.0` is planned for 2027-01-22. The open issues are:

- the [advanced functionality](FUNCTIONALITIES.md#advanced-functionality), which is defined but not implemented (#13),
- the web shows a calculated end for the incidences without an expected end (#97).

Phase 4 (version 0.2 - intermediate functionality and deployment) has two releases: `0.2.0`, published on 2026-12-22, and `0.2.1`, on 2026-12-24, which fixes what was found when running it on a server. The work of this phase includes:

- maps and lines, with their geographic path and their administration (issues #60 and #75),
- import of real maps and incidences (#11),
- statistics (#9),
- email alerts and confirmation of accounts (#10 and #61),
- preparation of the deployment, optimization and documentation (#81),
- fixes of the email alerts and of the incidences of EMT Madrid and Renfe (#87, #88 and #89),
- continuous deployment, with the quality control of each release and an automatic way back (#90 and #99).

Phase 3 ended with the release `0.1.0`, published on 2026-11-14.
