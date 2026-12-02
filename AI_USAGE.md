# AI usage

How AI was used to build this solution, and how to reproduce the setup.

## Tools

| Tool | Version | Role |
|---|---|---|
| Claude Code (CLI) | 2.1.333 | The coding agent: analysis, planning, code, tests and review |
| Claude Fable 5.2 | `claude-fable-5-2` | The model behind it |

## Setup

Everything the agent is configured with is in this repository:

| File | What it does |
|---|---|
| `CLAUDE.md` | The rules the agent loads at the start of every session: what must not change, scope, architecture, test conventions, git and process |
| `.claude/settings.json` | Permission rules. The agent must ask before it edits `TimeDeposit.java`, cannot run `git commit` or `git push`, and may run the test commands without asking |
| `.claude/agents/reviewer.md` | A read-only reviewer subagent. It checks uncommitted changes against the brief and `CLAUDE.md` |
| `.claude/agents/functional-style.md` | A read-only style checker subagent. It suggests `forEach` or streams in place of loops and `Optional` in place of null checks, where that costs no efficiency |
| `.claude/commands/review-changes.md` | `/review-changes` runs the reviewer |
| `.claude/commands/commit-message.md` | `/commit-message` drafts a commit message without committing |

To reproduce: install Claude Code, start it in the repository root and ask for a change. The files above load on their own.

## Workflow

The AI proposes; a human reviews and commits.

1. The work follows a step-by-step plan that was agreed before any code was written. Each step is one or more commit-sized changes.
2. The agent makes one change and runs the tests.
3. A reviewer subagent checks the work: single changes at first, then at each milestone (the finished refactoring, the finished API and the final state). A style-checking subagent checks the Java code.
4. The agent proposes a commit message and stops. It never stages, commits or pushes.
5. A human reviews the change, edits or rejects what is not right, and makes the commit.

## Log

One line per change. The change names are the ones the AI proposed; the commits carry the human's own messages. The last column records what the human changed or decided.

| # | Change | What the AI did | What the human changed or rejected |
|---|---|---|---|
| 0 | Analysis and plan, before any code | Read the brief and the code, and ran the untouched calculator in a throwaway harness. That run corrected an earlier AI-drafted claim: 1,206.00 on the basic plan rounds correctly, and 1,002.00 is the balance that shows the half-cent rounding issue. Drafted the step-by-step plan. | Decided that the AI never commits. Dropped the planned clarification questions in favour of stated assumptions. |
| 1 | `chore: add AI agent setup` | Wrote `CLAUDE.md`, the permission rules, the reviewer subagent, the two commands and this file. | Asked later for a second subagent that checks functional style, and for the matching code-style rules. Committed the setup last, after the code. |
| 2 | `build: add Maven wrapper` | Generated the wrapper with `mvn wrapper:wrapper`, added `java/.gitattributes` for the line endings of the two scripts, and ran the tests through both scripts. The first draft also changed the Java level, the Surefire version and the JUnit artifact. The reviewer subagent found that this mixed four changes into one commit, so they were taken out. | Kept the build on Java 17. |
| 3 | `test: pin calculator behaviour against a frozen copy of the original` | Generated the frozen copy from commit `c4ea358` with a script, so it is not retyped, and wrote the test that compares it with the calculator bit for bit. Checked on a scratch copy that the test fails when the calculation is changed to `balance * (0.01 / 12)`. The reviewer subagent replayed the comparison on its own and found that loosely matched plan names would go unnoticed. The functional-style subagent suggested stream rewrites for the five loops, which were tried on a scratch copy and then applied. | Moved the tests into `TimeDepositCalculatorTest` as a nested group and shortened the comments. |
| 4 | `test: cover the interest rules of the brief` | Added a second nested group with nine rule tests whose expected balances are worked out by hand from the brief, and removed the old test, which asserted nothing. Checked on a scratch copy that eight different changes to the calculator each fail at least one rule test. The reviewer subagent found a test that could not fail and an assumption that was not stated; both were fixed, and a case for basic and premium after one year was added. | |
| 5 | `refactor: use forEach and descriptive names in updateBalance` | Replaced the index loop with `forEach`, moved the work for one deposit into `addMonthlyInterest` and renamed the variables. The rules and the arithmetic are untouched, and the 14 tests, with the bit-for-bit comparison against the original, pass. | |
| 6 | `refactor: name the rates, day limits and months per year` | Gave the numbers in the interest calculation names, and wrote the student limit as `days <= 365` in place of `days < 366`. The 14 tests pass. | |
| 7 | `refactor: extract cent rounding and document why it stays as is` | Moved the rounding into `roundToCents` and documented why `new BigDecimal(double)` is kept: `BigDecimal.valueOf` would change existing results. Restored the two assumption comments on the constants at the human's request. The 14 tests pass. | Shortened the comments again and made `roundToCents` an instance method. |
| 8 | `refactor: move each plan's rules behind InterestPolicy` | Replaced the if/else chain with a strategy: `InterestPolicy`, one `FixedRatePolicy` for the three plans, and the catalogue `InterestPolicies`. The 30-day rule became part of each plan, which merged two planned steps into one. The 14 tests pass. The reviewer and the functional-style subagents then checked the whole refactoring and found nothing to fix. | Committed it in two parts: first the policy classes, with shorter comments, then the calculator's switch to them. |
| 9 | `build: add Spring Boot application skeleton` | Moved the POM to the Spring Boot 4.1.3 parent with `java.version` 17, added the web starter and the main class. Checked that the 14 tests pass on the managed versions, that the parent compiles with `--release 17`, and that the built application starts. Dependency names came from a project generated at start.spring.io. | |
| 10 | `feat: add OpenAPI contract for the two operations` | Wrote `openapi.yaml` with the two operations and the two response schemas. Checked in a scratch project that the generator turns it into an interface and DTOs that compile on Spring Boot 4.1.3, and that the running application serves the file. | Questioned POST without an id and the path name; kept both after the reasons were laid out. |
| 11 | `build: generate the API interface and DTOs from the contract` | Added openapi-generator-maven-plugin 7.28.0 with the options tried in the scratch project. The build generates the interface and the two response classes into `target/` and compiles them; the 14 tests pass and the build has no warnings. | |
| 12 | `feat: serve the contract in Swagger UI` | Added springdoc 3.2.1 and pointed its UI at the static contract. A scratch trial showed that the planned setting, the generated document switched off, also switches the UI off, so both stay on. Checked the UI, its configuration and the contract over HTTP on the running application. | |
| 13 | `feat: create the timeDeposits and withdrawals tables` | Added Flyway, the PostgreSQL driver, the first migration, `compose.yaml` and the datasource settings. Started the database with compose, ran the application and read the tables back: the names, types and foreign key are as the brief has them. | Changed the credentials, the script name and the table and column names to snake_case. The AI checked the result against a real database: the first version created no tables, and the fixed one does. |
| 14 | `feat: add persistence adapter for time deposits` | Brought the ports, entities, repository, adapter and tests over from the stack trial, adapted them to the snake_case names, and replaced the trial's merge of whole entities with an update of the balance column alone. 16 unit tests and 6 integration tests pass against PostgreSQL in Testcontainers. | |
| 15 | `feat: list time deposits with their withdrawals` | Brought the use case, the controller, its mapper and the API test over from the stack trial. 16 unit and 8 integration tests pass, and a run against the compose database returned the expected JSON. As a separate small fix, kept springdoc's generated document empty, so the contract is the only description of the API. | |
| 16 | `feat: update the balances of all time deposits` | Added the update use case, the calculator bean and the POST method, with two API tests. 16 unit and 10 integration tests pass. Ran the application with `spring-boot:run` against the compose database: POST returned 204, and the six demo rows then showed 10,000.00, 10,008.33, 10,025.00, 10,000.00, 10,000.00 and 10,041.67. The reviewer and the functional-style subagents then checked the whole API work. | |
| 17 | `feat: seed demo deposits and withdrawals` | Added the demo rows as a repeatable Flyway migration in its own location and limited the integration tests to the schema location. Started the application twice against the compose database: the rows are loaded once, one update shows every rule, and a restart keeps the updated balances. | |
| 18 | `test: enforce dependency rules with ArchUnit` | Wrote five ArchUnit rules for the hexagonal layout. The first run failed one of them: `@Transactional` brings two enum types with it, which the rule now allows. Checked on a scratch copy that five deliberate violations each fail a rule. | |
| 19 | `test: cover the demo data and the all-or-nothing update` | Added the two tests the review asked for: a start with the demo data followed by one update, and a rollback when saving one deposit fails. Checked on a scratch copy that the rollback test fails without `@Transactional` on the update service and that the demo-data test fails on a broken seed script. | |
| 20 | `docs: add solution README` and `docs: point the root README at the solution` | Drafted `java/README.md` (how to run, the Swagger walkthrough, tests, design, decisions, assumptions, the analysis of the original code and the known limitations) and a pointer at the top of the root README. Followed the README word for word on the development machine: compose, `spring-boot:run`, Swagger UI and both `curl` commands gave the documented results. | |
| 21 | `chore: remove stale IDE module file` | Removed the kata's leftover IntelliJ module file, which declared Java 8. Checked the whole change against the brief: only `java/`, the root README and the AI setup are touched, `TimeDeposit.java` and the other language folders are identical to the kata, no import is unused, and the full build passes. A reviewer subagent then read the final state against the brief and the README: the solution meets the brief, and four statements in the README were made more exact after its findings. | |
| – | Review of the API work | The reviewer subagent read everything since the refactoring and found nothing that must be fixed: two operations, the five fields, both tables with their constraints, and every import pointing inwards. It suggested three more tests: every plan earning through the API, a start with the demo data, and a rollback. The functional-style subagent found no loop or null check to change. | |
| – | Stack trial in a scratch folder, not committed | A background agent built both endpoints end to end to prove the stack before the code entered the repository: Spring Boot 4.1.3, Hibernate with `PhysicalNamingStrategyStandardImpl` and `globally_quoted_identifiers` for the quoted table names, Flyway, Testcontainers 2.0.5 with `@ServiceConnection`, `RestTestClient` for HTTP tests. Result: 16 unit and 10 integration tests pass, and the two endpoints return the expected balances over real HTTP against the compose database. It also found that springdoc's generated document describes the POST with a 200 response, where the contract says 204. | |

## Summary of AI-assisted parts

Every part of the solution was built the same way: the agent proposed one change, ran the tests, and a human reviewed, edited and committed it.

| Part | What the AI did | What the human did |
|---|---|---|
| Analysis and plan | Read the brief and the code, ran the original calculator to establish facts about its arithmetic, and drafted a step-by-step plan | Chose between the options, cut what was out of scope, and set the rule that the AI never commits |
| Tests of the calculator | Wrote the comparison with a frozen copy of the original and the rule tests, and checked on scratch copies that each test fails when its rule is changed | Restructured them into nested groups in one class and decided which review findings to take |
| Refactoring | Proposed each step and proved it with the comparison tests | Edited names, constants and comments, and split one step into two commits |
| API, database and persistence | A background agent first built both endpoints in a scratch folder to prove the stack. The code then entered the repository one step at a time, each checked against a real database | Changed the database names and credentials, and questioned the design of the update endpoint before accepting it |
| Reviews | A reviewer subagent and a style-checking subagent read the work at each milestone | Decided what to fix |
| Documentation | Drafted the README and this file | Edited and committed them |

Why AI was used this way: it is fast at writing and at checking by running things, so the checks could be much more thorough than by hand (about 122,000 comparisons with the original, deliberate breakage to prove that tests can fail, a full trial of the stack before the first API commit). The design decisions and every commit stayed with the human.
