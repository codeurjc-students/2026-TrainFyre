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

The current phase is Phase 5 (version 1.0 - advanced functionality), whose release `1.0.0` is planned for 2027-01-22. Its work is the [advanced functionality](FUNCTIONALITIES.md#advanced-functionality) (#13). The import of the data that it needs was done between 2026-12-27 and 2026-12-31:

- archive of the original readings, and incidences that do not come back when they are deleted (#136 and #137),
- timetables of Renfe, trips of each day and how the incidences affect them (#138, #139 and #140),
- running trains of Renfe, their real hours, their delay and the closing of each day (#141, #142 and #143),
- stops of the lines (#144),
- state of the sources and timetables of EMT Madrid (#146 and #147),
- faults found on the way (#151, #156, #157, #163, #165, #170, #172, #174 and #176) and faster unit tests (#167).

The functionality itself was done between 2026-12-31 and 2027-01-01:

- stops, running trains and next departures in the view of a line (pull requests #184, #193, #194, #202 and #204),
- punctuality of the trains (pull requests #210, #212 and #214),
- state of the data sources (#215),
- reliability score of the lines and the maps (#217),
- impact of an incidence (#218),
- how the followed lines were last week (#219).

What remains before publishing `1.0.0` is the review of the server and the checks that need days of real data (#148).

Phase 4 (version 0.2 - intermediate functionality and deployment) has three releases: `0.2.0`, published on 2026-12-22, `0.2.1`, on 2026-12-24, which fixes what was found when running it on a server, and `0.2.2`, on 2026-12-27, which fixes what was found by reviewing the published application. The work of this phase includes:

- maps and lines, with their geographic path and their administration (issues #60 and #75),
- import of real maps and incidences (#11),
- statistics (#9),
- email alerts and confirmation of accounts (#10 and #61),
- preparation of the deployment, optimization and documentation (#81),
- fixes of the email alerts and of the incidences of EMT Madrid and Renfe (#87, #88 and #89),
- continuous deployment, with the quality control of each release and an automatic way back (#90 and #99),
- review of the published version, in 12 blocks (#103 to #114), the parallel tests (#125) and what the rehearsal of the update found (#131).

Phase 3 ended with the release `0.1.0`, published on 2026-11-14.
