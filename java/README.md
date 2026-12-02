# Time deposit service: the Java solution

This folder holds the solution to the kata described in the [root README](../README.md): the refactored interest calculator, and a REST API with two operations on top of it.

## Run it

You need JDK 17 or newer and Docker. From this folder (`java/`):

```
docker compose up -d --wait
./mvnw spring-boot:run
```

In Windows PowerShell the second command is `.\mvnw.cmd spring-boot:run`. If `./mvnw` answers "Permission denied" on macOS or Linux, run `chmod +x mvnw` once.

- `docker compose up -d --wait` starts PostgreSQL 17 and waits until it accepts connections. It listens on host port 5433, so it does not collide with a PostgreSQL on 5432.
- The application starts on `http://localhost:8080`. On its first start it creates the two tables and loads six demo deposits.

To stop: `Ctrl+C`, then `docker compose down -v`. That also throws the data away, so the next start begins with fresh demo data.

## Try the two endpoints in Swagger UI

Open `http://localhost:8080/swagger-ui.html`. It shows the contract, [`openapi.yaml`](src/main/resources/static/openapi.yaml), with its two operations.

1. Open **GET /time-deposits**, press **Try it out**, then **Execute**. You get the six demo deposits, each at 10,000.00.
2. Open **POST /time-deposits/balance-updates**, press **Try it out**, then **Execute**. The answer is `204` with no body: one month of interest was added to every deposit.
3. Execute **GET /time-deposits** again and compare the balances with the table.

| id | Plan | Days | Before | After one update | Rule it shows |
|---|---|---|---|---|---|
| 1 | basic | 30 | 10000.00 | 10000.00 | No interest in the first 30 days |
| 2 | basic | 31 | 10000.00 | 10008.33 | 1% a year: 10,000 × 0.01 ÷ 12 = 8.33 |
| 3 | student | 365 | 10000.00 | 10025.00 | 3% a year, on the last day of the first year |
| 4 | student | 366 | 10000.00 | 10000.00 | No interest after 1 year |
| 5 | premium | 45 | 10000.00 | 10000.00 | Interest starts after 45 days |
| 6 | premium | 46 | 10000.00 | 10041.67 | 5% a year: 10,000 × 0.05 ÷ 12 = 41.67 |

Deposits 2 and 6 have withdrawals, which are listed with them. Every further POST adds another month: a second one takes deposit 2 to 10,016.67.

The same with `curl`:

```
curl http://localhost:8080/time-deposits
curl -i -X POST http://localhost:8080/time-deposits/balance-updates
```

In Windows PowerShell write `curl.exe`, because `curl` alone is an alias for a different command there.

## Run the tests

| Command | What runs | Needs Docker |
|---|---|---|
| `./mvnw test` | The unit tests | No |
| `./mvnw verify` | The unit tests and the integration tests (`*IT`) | Yes |

| Test class | What it proves |
|---|---|
| `TimeDepositCalculatorTest`, group `CompareWithOriginal` | The refactored calculator gives the same result as a frozen copy of the original code, bit for bit, for about 122,000 deposits: every day from 0 to 400, every whole balance up to 20,000 and every cent amount up to 200.00 |
| `TimeDepositCalculatorTest`, group `InterestRules` | The rules of each plan, with expected balances worked out by hand, and three days around every limit (30, 45 and 365) |
| `TimeDepositPersistenceMapperTest` | A balance is stored in whole cents: 6.029999999999999 becomes 6.03 |
| `ArchitectureTest` | The dependency rules between the packages (see Design) |
| `TimeDepositPersistenceAdapterIT` | The migration, the queries and the balance update against a real PostgreSQL |
| `TimeDepositApiIT` | Both endpoints over real HTTP: the JSON, a second update, and that a failed update changes no balance |
| `DemoDataIT` | The application starts with the demo data, and one update gives the table above |

The integration tests start their own PostgreSQL with Testcontainers; they do not use the database from `compose.yaml`. One of them makes an update fail on purpose, so the build output shows one application error with a stack trace. That is expected.

## Design

The code follows a hexagonal layout. Dependencies point inwards, towards the domain, and `ArchitectureTest` checks that on every build.

```
org.ikigaidigital
├── TimeDeposit, TimeDepositCalculator       the two shared classes of the kata
├── InterestPolicy, FixedRatePolicy,
│   InterestPolicies                         the interest rules, package-private
├── TimeDepositApplication                   the Spring Boot main class
├── domain                                   Withdrawal, TimeDepositDetails
├── application
│   ├── port.in                              ListTimeDepositsUseCase, UpdateBalancesUseCase
│   ├── port.out                             TimeDepositRepository, TimeDepositDetailsReader
│   └── service                              the two use cases
├── adapter
│   ├── in.rest                              the controller and its mapper
│   └── out.persistence                      JPA entities, repository, adapter and mapper
└── config                                   declares the calculator as a bean
```

**Listing.** The controller calls `ListTimeDepositsUseCase`. The persistence adapter reads every deposit with its withdrawals in one query, ordered by id, then by date. The balance stays a decimal from the database to the JSON.

**Updating.** The controller calls `UpdateBalancesUseCase`. In one transaction it loads every deposit, lets `TimeDepositCalculator.updateBalance` add one month of interest, and saves the new balances. Saving writes the balance column and nothing else.

**The contract comes first.** `openapi.yaml` is written by hand. The build generates the interface `TimeDepositsApi` and the response classes from it, the controller implements that interface, and Swagger UI shows the same file.

### The interest rules

The original calculator held every rule in one if/else chain. Now each plan has an `InterestPolicy`, which works out one month of interest for a deposit:

- `FixedRatePolicy` covers the three plans of the brief. They differ only in data: a yearly rate, the days without interest, and an optional last day with interest.
- `InterestPolicies` is the catalogue from plan type to policy. An unknown plan type gets a policy that pays nothing.
- `TimeDepositCalculator` looks up the policy, rounds the interest to cents and adds it to the balance.

To add a plan of the same shape, add one entry to `InterestPolicies`. A plan with a different kind of rule (tiers, bonuses, anything that reads the deposit) is a new class that implements `InterestPolicy`, plus its entry.

`TimeDeposit` is untouched, and `TimeDepositCalculator` keeps its public constructor and `updateBalance(List<TimeDeposit>)`, so code that uses the two shared classes still compiles and, for valid input, gets the same results.

## Decisions

| Decision | Why |
|---|---|
| `POST /time-deposits/balance-updates`, answering 204 | The server works out the new balances and the client sends nothing. Calling it twice adds two months, so it is not idempotent, which rules out PUT |
| Contract first, with a generated interface | The code cannot drift from the contract, and Swagger UI shows the contract itself |
| snake_case names in the database | The SQL convention. The API keeps the names of the brief in its JSON |
| Saving updates only the balance | An update cannot touch the plan, the days or the withdrawals |
| Decimals for listing, `double` only on the update path | The shared calculator works in `double` and must not change. A balance becomes a `double` when it is loaded for an update and a decimal again when it is saved. Listing never leaves decimals |
| Flyway for the schema, Hibernate only validates | One place defines the tables |
| Demo data as a separate, repeatable migration | The tests can leave it out, and it takes no schema version number |
| Tests against a real PostgreSQL, without mocks | The queries and the transaction are what can go wrong |

## Assumptions

Where the brief is silent, the behaviour of the original code decides.

1. The rates are yearly, and one month earns a twelfth of the rate.
2. No plan earns interest in its first 30 days. Premium earns from day 46. "No interest after 1 year" means that day 365 is the last day on which the student plan earns.
3. Plan types match exactly, case included. A deposit with an unknown plan type earns nothing.
4. One update call adds exactly one month of interest to every deposit and leaves its days as they are. Calling it again adds another month.
5. The balance already reflects the withdrawals. Withdrawals are listed and do not change the interest.
6. The list returns every deposit, ordered by id, without pagination. A withdrawal is shown as `id`, `amount` and `date`.
7. The brief names the tables and columns in camelCase (`timeDeposits`, `planType`, `timeDepositId`). The database uses snake_case (`time_deposits`, `plan_type`, `time_deposit_id`).
8. "Decimal" is `NUMERIC(19, 2)`, "Date" is `DATE`, and ids come from whoever inserts the rows.
9. Balances are stored in whole cents, rounded half up, after each update.
10. Swagger UI and the contract file are documentation, not API endpoints. The API has exactly the two operations.
11. Invalid input, such as a missing plan type or balance, is out of scope, as the brief says. Its behaviour is not preserved in every case: a deposit without a plan type that is 30 days old or younger used to keep its balance and now fails.

## What the original code looked like

- **Kept:** the behaviour, which the brief says is correct; the split between the data class and the calculator; and the method that takes the whole list, which fits "update all balances".
- **Fixed inside the calculator:** every plan's rule sat in one conditional on string literals, one method did six jobs, the numbers 30, 45, 366, 0.01, 0.03, 0.05 and 12 had no names, and the 30-day rule was wired in front of every plan.
- **Fixed around it:** the only test asserted `1 == 1`, there was no Maven wrapper, and there was no application layer, API, contract or database.
- **Left as it is, on purpose:** money is a `double` in the shared classes. The interest is rounded to cents, but the new balance is not rounded again, so 6.02 becomes 6.029999999999999. The rounding uses `new BigDecimal(double)`, so a half cent on paper can round down: 1,002.00 at 1% a year pays 0.83, not 0.84. Changing either would change existing results, which the brief does not allow. Both are pinned by tests.

## Known limitations

- An exact half cent of interest can round down, as described above.
- Calling the update twice adds two months. Nothing records which month was already applied.
- The days of a deposit never advance.
- All deposits are loaded and saved in one transaction, and the list has no pagination.
- Two updates at the same moment can both read the same balance, so one month can be lost.
- The update goes through `double`, which is exact up to about 70 trillion. A larger balance would be saved inexactly.
- Storing whole cents after each update can differ by a cent from compounding in `double` without storing.

What would come next: a record of applied periods, so that the update becomes an idempotent `PUT` for a given month; processing in chunks with batched updates; pagination for the list; locking for concurrent updates; and a `BigDecimal` calculator introduced as a new version next to the shared one.

## AI usage

How AI was used to build this, and how to reproduce the setup, is in [`AI_USAGE.md`](../AI_USAGE.md).
