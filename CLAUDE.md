# CLAUDE.md

Rules for AI agents working in this repository. The kata solution lives in `java/`.

## Source of truth

- The brief is `README.md`. Read it before any change.
- Where the brief is silent, the behaviour of the original code decides. The original is commit `c4ea358`; compare against it with `git diff c4ea358 -- java`.
- When something is still ambiguous, make a logical assumption and justify it in a code comment where it applies.

## What must not change

- **`TimeDeposit.java`** (`java/src/main/java/org/ikigaidigital/`): changes need explicit human approval. It is a shared class and must not get a breaking change.
- **`TimeDepositCalculator`** stays in `org.ikigaidigital` and keeps its public no-argument constructor and `public void updateBalance(List<TimeDeposit>)`.
- **The behaviour of `updateBalance`**, bit for bit:
  - Interest is `balance * annualRate / 12`, evaluated left to right in `double`.
  - It is rounded with `new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP).doubleValue()`.
  - The new balance is `balance + roundedInterest` and is not rounded again.
  - No precomputed monthly rate and no `BigDecimal.valueOf` in this calculation. Both change results.
  - `setBalance` is called for every deposit, including those that earn nothing.
- **Plan types** match exactly and case-sensitively (`basic`, `student`, `premium`). Unknown types earn nothing.

## Scope

- Exactly two API operations: list all time deposits, and update all balances. No Actuator, no other controllers.
- Not wanted: validation, exception handlers, authentication, pagination, caching, creating deposits or withdrawals, advancing `days`.
- Work only in `java/`, the root documents and the AI setup (`CLAUDE.md`, `AI_USAGE.md`, `.claude/`). The other language folders stay untouched.
- Do not add an abstraction without a clear benefit.

## Architecture

Hexagonal, inside `org.ikigaidigital`:

- The root package (`TimeDeposit`, `TimeDepositCalculator`, the interest policies) and `domain` depend only on the JDK and each other. The main class is the one exception.
- `application` holds the use-case ports (`port.in`, `port.out`) and services (`service`). It depends on the packages above and the JDK. From Spring it uses only `@Service` and `@Transactional`.
- `adapter.in` and `adapter.out` depend inwards and never on each other.
- Nothing outside `adapter`, `config` and the main class depends on `adapter`.
- `config` wires the classes that carry no framework annotations, such as `TimeDepositCalculator`.

## Code style

- Functional style: `forEach` or streams in place of `for` loops, where that reads at least as clearly and costs no efficiency. No `parallelStream`, no boxing in numeric loops, no extra passes over the data.
- No explicit null checks. A value that may be absent is an `Optional`. Do not add null handling that the code does not have: invalid input is out of scope.
- `OriginalTimeDepositCalculator` in the test sources is exempt. It is a frozen copy of the original code.
- The `functional-style` subagent checks these rules and suggests rewrites.

## Tests

- Test behaviour and results, not calls. No mocks.
- Three points per boundary: below, on and above. For a 30-day limit that is 29, 30 and 31.
- Use 10,000.00 as the balance in rule tests. It gives exact cents on every plan.
- Every test states in its name the behaviour it protects. No redundant tests.
- Integration tests end in `IT`.

## Build and test commands

Run them from `java/`. The Maven wrapper downloads Maven itself, so JDK 17 or newer is the only prerequisite.

- `./mvnw test` runs the unit tests. In PowerShell: `.\mvnw.cmd test`.
- `./mvnw verify` also runs the integration tests (`*IT`). They need Docker running.

## Git

- Never stage, commit or push. Never run a git command that changes the index, the history or uncommitted work (`add`, `rm`, `mv`, `commit`, `push`, `reset`, `restore`, `checkout`, `stash`, `clean`).
- Read-only git is fine (`status`, `diff`, `log`, `show`, `ls-files`).
- The human reviews every change and makes every commit.

## Process

- One commit-sized change at a time, and one logical change per commit.
- Run the tests after each change.
- Then propose a commit message (`test:`, `refactor:`, `feat:`, `build:`, `docs:` or `chore:`) and stop.
- Add one line to the log in `AI_USAGE.md` for each change.
