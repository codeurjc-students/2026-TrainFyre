# AI_USAGE

This file serves as a record of AI usage in this project;
each entry corresponds to a specific use of a particular tool.

As with the changelog, the entries are ordered so that the oldest
appear at the end and the newest at the beginning of the document.

All content generated with AI assistance has been reviewed and adapted by the student, who remains responsible for the correctness and quality of the project deliverables.

## Template

* Date
* Phase
* Objective
* Tool
* Specific version
* Tool configuration (model, reasoning level, agentic mode, chat vs. plan, etc.)
* Usage details (examples): 
  * When an error occurred, the prompt was copied, and the AI was asked to identify possible reasons for the error.
  * The AI was provided with a general description of the problem and asked to generate a significant portion of the code.
* Tool add-ons: Plugins, skills, MCP servers, tools, etc.
* Context files regarding AI usage in the project (CLAUDE.md or similar)
* If tools relying on specific files for AI-driven development are used (e.g., Spec-Driven Development tools), indicate the location of these documents within the repository and how they were utilized.

## Claude Code: import of the timetables and the trains

* Date: From 2026/12/27 to 2026/12/31
* Phase: 5
* Objective: Import the timetables, the running trains and the stops, which are the data that the advanced functionality needs
* Tool: Claude Code (Anthropic), in the terminal and connected to IntelliJ IDEA
* Specific version: 2.1.358, the one installed at the end of the work
* Tool configuration: Agentic mode, with access to the files and the terminal of the project, to GitHub, to Docker and to the browser. Model Claude Opus 5.6. The reasoning level was not recorded
* Usage details:
  * The starting point was a plan written before, divided into 5 phases, which is not stored in the repository. Each phase began with a review of its logic against the real files of the providers.
  * **Decisions**: before each phase the AI asked its questions in a single message, with a recommendation in each one, and the student accepted, changed or rejected them. For example, the student decided that the delay comes from the forecast of Renfe with the measured one as a second option, that a notice that only names a stop is still discarded, and that every rule that depends on the data of a provider has to be in `ingest`, which made the AI move two that were in other modules.
  * **Code**: at the request of the student, the AI wrote the production code of the backend and its tests, with Test-Driven Development: the failing test of each rule is in a commit of its own, before the code that makes it pass.
  * **Verification**: automated tests, SonarQube Cloud in each pull request, and the real sources in a local copy of the application. The rules of the trains were compared with the live map of Renfe, and the real readings that were archived were replayed with an independent script.
  * **Reviews by other agents**: other instances of the same tool, without the previous conversation, reviewed the logic of the most delicate changes and the stored data, without writing code. They found faults that the tests did not cover, such as a timetable without trips that was accepted as a good one.
  * **Management and documentation**: the AI created the issues, the branches and the pull requests, merged them when every check passed, and updated the documentation of this repository. For each phase it wrote a summary for the student, with the order in which to read the classes and the decisions.
  * The commits, the issues and the pull requests have only the identity of the student, including the ones that the AI created at their request.
* Tool add-ons:
  * Skill `/tests`, with the conventions of the tests of the backend.
  * SonarQube MCP server, Claude in Chrome, to compare the trains with the web of Renfe, and the Gmail connector, to tell the student that a phase had ended.
* Context files regarding AI usage in the project: `CLAUDE.md`.
* AI-driven development files: The plan of the work and the summary of each phase, which are not stored in the repository.

## Claude Code: review and fixes of version 0.2.2

* Date: From 2026/12/25 to 2026/12/27
* Phase: 4
* Objective: Fix the faults found by reviewing the published version 0.2.1, before starting the advanced functionality
* Tool: Claude Code (Anthropic), in the terminal and connected to IntelliJ IDEA
* Specific version: 2.1.358
* Tool configuration: Agentic mode, with access to the files and the terminal of the project, to GitHub and to the browser. Model Claude Opus 5.6. The reasoning level was not recorded
* Usage details:
  * The starting point was a list of 74 faults and improvements of the published version. The work was divided into 12 blocks, each one with its issue, its branch and its pull request.
  * **Decisions**: they were taken step by step. Before each change, the AI explained the problem with an example, the options and what each one would touch, and recommended one. The student chose, changed or rejected the proposals, and nothing was implemented before the answer. For example, the student raised the limits of the sign-in for shared networks, kept Metro de Madrid as it was, and asked that the texts for the search engines name no transport operator.
  * **Code**: unlike in the rest of the phase, the AI wrote the production code of the backend as well as its tests, at the request of the student, because it was mostly the correction of code and patterns that the student had already developed and knew. The changes with a business rule followed Test-Driven Development, with the failing tests in a commit of their own.
  * **Verification**: automated tests, screenshots with the real incidences, SonarQube Cloud in each pull request, and an update from 0.2.1 rehearsed on a local copy, where the AI found faults that the tests did not cover.
  * **Management and documentation**: the AI also created the issues and the pull requests, and updated the documentation of this repository. It wrote the first version of the privacy policy and the legal notice, which the student read and approved.
  * The student reviewed the changes. The commits, the issues and the pull requests have only the identity of the student, including the ones that the AI created at their request.
* Tool add-ons:
  * Skill `/tests` and the design rules of `DESIGN.md`, the same as in version 0.2.
  * SonarQube MCP server and Claude in Chrome, to check the published application and its server.
* Context files regarding AI usage in the project: `CLAUDE.md`.
* AI-driven development files: `PRODUCT.md`, `DESIGN.md` and `.impeccable/`.

## GitHub Copilot CLI: drafts of the documentation of version 0.2

* Date: 2026/12/22
* Phase: 4
* Objective: Write drafts of the documentation of version 0.2
* Tool: GitHub Copilot CLI (`@github/copilot`), executed locally
* Specific version: The latest one when it was executed with `npx` (number not recorded)
* Tool configuration: Non-interactive mode, with a limit of credits. The model was not recorded. It worked on a copy of the repository without the Git history, with permission to write files and without permission to run commands
* Usage details:
  * It was launched from Claude Code, only to write drafts of documentation. It did not write code, commits or pull requests.
  * The drafts were checked against the code and corrected before they were added to the repository, because they left out sections that the guide of the tutors requires.
* Tool add-ons: None (its integrated MCP servers were disabled).
* Context files regarding AI usage in the project: None specific to this tool.
* AI-driven development files: None.

## Claude Code: development of version 0.2

* Date: Throughout Phase 4 (from 2026/11/15 to 2026/12/22)
* Phase: 4
* Objective: Develop the intermediate functionality, its tests, the deployment, the optimizations and the documentation of version 0.2
* Tool: Claude Code (Anthropic), used from JetBrains Air
* Specific version: Claude Code is updated automatically; the last version used in the phase is 2.1.325
* Tool configuration: Agentic mode, with access to the files and the terminal of the project. Models Claude Sonnet 5.5, Claude Opus 5.5 and Claude Opus 5.6. The reasoning level was not recorded
* Usage details:
  * **Backend, domain and business logic**: Test-Driven Development. The student defined the business rules and the signatures, the AI wrote the failing tests from them, the student implemented the code that makes them pass, and both refactored it together.
  * **Backend, repetitive parts** (request and response records, exception handlers, mechanical refactorings): the AI wrote the tests and the code, following the same cycle of commits.
  * **Deployment and optimizations** (issue #81): at the request of the student, the AI also wrote the production code, the Compose files, the scripts and the load tests, and ran the measurements. The student took the decisions, such as Liquibase, AutoHttps or keeping PostgreSQL instead of ScyllaDB.
  * **Frontend**: the AI had more autonomy to create, extend and refactor the client from the API documentation, with its tests, within the architecture, the accessibility rules and the visual design accepted by the student.
  * **Quality**: correction of the problems reported by SonarQube Cloud and translation to English of the comments and the names of the tests that were in Spanish.
  * **Documentation**: update of the documents of this repository, compared with the code, the guide of the tutors and the rubric of the phase. The AI also took the screenshots and recorded the video with Playwright, and its narration is a synthetic voice of Windows.
  * The commits have only the identity of the student, including the ones that the AI created at their request.
* Tool add-ons:
  * Skill `/tests`, written for this project in `.claude/skills/tests`: conventions to write the failing tests of the backend.
  * Skill Impeccable 4.12.1, in `.claude/skills/impeccable`, with its review agents in `.claude/agents`: design, review and accessibility of the interface.
  * SonarQube MCP server: to read the quality gate and the issues of the project.
* Context files regarding AI usage in the project: `CLAUDE.md` (commands, architecture, conventions, and how the work is divided between the student and the AI), which replaced the files of `.junie/guidelines/` at the beginning of the phase.
* AI-driven development files: `PRODUCT.md` (users and purpose of the product), `DESIGN.md` and `.impeccable/` (visual system and direction of the screens). The design skill reads them before changing the interface, and they are updated after each visual change.

## Claude: documentation of version 0.1

* Date: 2026/11/14
* Phase: 3
* Objective: Update the whole project documentation to the structure required for Phase 3, using the code of the repository as the only source of truth
* Tool: Claude (Anthropic)
* Specific version: Claude Sonnet 5.5 (configured model `claude-sonnet-5-5`; the model that serves a turn can differ from the configured one)
* Tool configuration: Agentic mode with access to a Linux workspace (file reading and editing, shell, web search), working on a read-only clone of the repository branch `51-alignment-with-project-evaluation-guidelines`. Delivered the result as a zip file that the student applied and committed.
* Usage details:
  * The AI was given the Word guide of the tutors and asked to rewrite the documentation following it, without adding anything that is not implemented.
  * The AI read the code (controllers, security configuration, domain model, persistence, Docker files, workflows, tests, frontend) and compared it with the existing documentation, correcting statements that did not match the code (technologies and versions that are not used, features that are not implemented).
  * It generated the new documents (features, detailed functionalities, execution, architecture with Mermaid diagrams, development guide, quality control, CI/CD and releases, REST API), the OpenAPI additions for the avatar endpoints, the HTML rendering of the specification and the Postman collection.
  * It ran the frontend coverage command to obtain the statistics included in the quality control document.
  * The student reviewed the result and provided the information that cannot be derived from the code (IDEs, AI usage, screenshots and video).
* Tool add-ons: None.
* Context files regarding AI usage in the project: None.
* AI-driven development files: The Word guide of the tutors was supplied as an attachment to the chat; it is not stored in the repository.

## Claude: refactoring of the frontend

* Date: 2026/11/05 (approximate: date of the commit "refactor frontend for better quality")
* Phase: 3
* Objective: Refactor the frontend to improve its quality and structure (components, hooks, API layer and model)
* Tool: Claude (Anthropic)
* Specific version: Claude Sonnet 5.5
* Tool configuration: Chat, reasoning level medium
* Usage details:
  * The AI refactored the frontend code and proposed improvements to its structure.
  * The student reviewed every change manually and verified it by running the automated tests.
* Tool add-ons: None.
* Context files regarding AI usage in the project: None.
* AI-driven development files: None.

## Qwen 3.6 (local model): TDD pair programming

* Date: Occasional trials during Phase 3 (until 2026/11/14)
* Phase: 3
* Objective: Try a locally executed model as the pair programming agent, with the same TDD workflow used with Junie and Copilot
* Tool: Qwen 3.6, executed locally and connected to JetBrains Air
* Specific version: Qwen 3.6, executed with llama.cpp from the terminal (size and quantization not recorded)
* Tool configuration: Local model connected to JetBrains Air as an additional agent
* Usage details:
  * Same red, green, refactor workflow as with the other agents.
  * It was used as a trial, to evaluate working without a cloud service.
* Tool add-ons: the same MCP server enabled in JetBrains Air.
* Context files regarding AI usage in the project: `.junie/guidelines/` (see the Junie entry)
* AI-driven development files: None.

## JetBrains Junie: TDD pair programming

* Date: Throughout Phase 3 (until 2026/11/14)
* Phase: 3
* Objective: Develop the backend (users, security, avatars, incidences) and its tests following Test-Driven Development
* Tool: JetBrains Junie, connected through JetBrains Air
* Specific version: Junie Lite (free plan). Junie and JetBrains Air were updated automatically with the IDE during the phase, so no fixed version number was recorded
* Tool configuration: Agent working as a pair programmer from JetBrains Air, which is integrated in the IDE (IntelliJ IDEA and WebStorm) and is the component that connects the agents (Junie, GitHub Copilot and Claude) to the project for better integration and communication
* Usage details:
  * Red, green, refactor cycle: the AI writes the failing test, the student implements the code that makes it pass, and both refactor the code together while keeping the tests green.
  * The commit history reflects the cycle: tests are committed (`test(...)`) before the code that satisfies them (`feat(...)`), followed by refactoring commits.
  * The student reviews and adapts every change before committing it.
* Tool add-ons: the MCP server that JetBrains installs automatically with the IDE (latest update), enabled in JetBrains Air during the whole phase
* Context files regarding AI usage in the project: `.junie/guidelines/` (see below)
* AI-driven development files: The guideline files in `.junie/guidelines/`, which are in the tag `0.1.0` and were removed in Phase 4, are instructions for the agents. They were created during the phase and refined while trying them with the agents:
  * `TDD_PAIR_PROGRAMMING.md`: roles and steps of the red, green, refactor workflow.
  * `TESTING_CONVENTIONS.md`: package structure, naming and conventions of the tests.
  * `SONARQUBE_QUALITY.md`: quality and security rules that the generated code has to follow.
  * `JETBRAINS_AI_PRO_TIPS.md`: tips to work with the AI assistant in the IDE.

## GitHub Copilot: TDD pair programming

* Date: Throughout Phase 3 (until 2026/11/14)
* Phase: 3
* Objective: Develop the backend and its tests following Test-Driven Development, in the same way as with Junie
* Tool: GitHub Copilot, connected through JetBrains Air
* Specific version: GitHub Copilot, updated automatically (no fixed version recorded). The model was chosen automatically ("Auto") for each prompt
* Tool configuration: Model selection in automatic mode ("Auto"). Agent working as a pair programmer from JetBrains Air (IntelliJ IDEA and WebStorm)
* Usage details:
  * Red, green, refactor cycle: the AI writes the failing test, the student implements the code that makes it pass, and both refactor the code together.
  * The student reviews and adapts every change before committing it.
* Tool add-ons: the same MCP server enabled in JetBrains Air.
* Context files regarding AI usage in the project: `.junie/guidelines/` (see the Junie entry)
* AI-driven development files: None.

## GitHub Copilot: repository audit

* Date: 2026/10/06
* Phase: 2
* Objective: Validate the repository and clean up the documentation against the Phase 2 requirements
* Tool: GitHub Copilot
* Specific version: GitHub Copilot, model chosen automatically by the service (not recorded)
* Tool configuration: Chat from the GitHub website, for code analysis and repository review
* Usage details:
  * Audit of the repository against the Phase 2 specification.
  * Removal of documentation that did not match the implementation (references to Spring Security, the template README of the frontend).
  * Documentation of the real API endpoints of `IncidenceController`.
  * Validation of the CI/CD workflows, the test strategy and the build configuration, and a consistency check between the documentation and the code.
  * Organization of the repository structure and modularization of the README into the `docs` folder, and generation of CI and test guidance aligned with the project.
* Tool add-ons: None.
* Context files regarding AI usage in the project: None.
* AI-driven development files: None.

## OpenAI ChatGPT

* Date: 2026/09/07
* Phase: 1
* Objective: Documentation and analysis
* Tool: OpenAI ChatGPT
* Specific version: GPT-5.6 Luna
* Tool configuration: Chat
* Usage details:
  * It was used to review and refine the project's README, particularly the functional and technical objectives, the methodology description, and the analysis section.
  * It was used to improve the consistency and clarity of the English documentation.
  * It was used to review the domain analysis, including the distinction between entities, value objects, and domain/integration events following the project's DDD approach.
  * It was used to check the README against the requirements defined for Phase 1 and identify missing or potentially incomplete documentation.
  * The AI-generated suggestions were reviewed and adapted by the student before being incorporated into the project documentation.
* Tool add-ons: None.
* Context files regarding AI usage in the project: None.
* AI-driven development files: None.

## Google Gemini

* Date: 2026/08/16
* Phase: 1
* Objective: Research
* Tool: Google Gemini
* Specific version: Gemini 3.5 Flash
* Tool configuration: Chat (from Google research)
* Usage details: 
  * It was used directly from google browser to quickly research important topics such as similar apps to this one.
  * It was also used to check how to create a table in markdown.
* Tool add-ons: None.
* Context files regarding AI usage in the project: None.
* AI-driven development files: None.
