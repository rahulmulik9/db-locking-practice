# salary-locking: Two users updating the same row

This file replaces the two older copies of `Salary_Locking_Project.md`.

## Current status (30 December 2026)

**All steps, 0 to 7, are complete.** Each problem is now its own Spring Boot app in its own folder, and all apps share one database.

**Next:** the small clean-up below, then interview practice.

Repo: https://github.com/rahulmulik9/db-locking-practice

### Small clean-up

- `6-stale-form`: in the service comment, change "there is only one object" to "one row, but each save reads it into a new object".
- `2-optimistic-failure`: delete `Employee`, `EmployeeRepository` and `LostUpdateRepository`, and remove the `Employee` lines from `DataLoader`.
- `document/Notes.md`: replace it with the latest notes (note 10 is missing).

### Results

| Part | URL | Expected | Actual |
|---|---|---|---|
| Step 1 problem | `/lost-update/problem` | 57,000 | 55,000 or 52,000 |
| Step 1 fix 1, atomic | `/lost-update/fix/atomic` | 57,000 | 57,000 |
| Step 1 fix 2, pessimistic | `/lost-update/fix/pessimistic` | 57,000 | 57,000 |
| Step 1 fix 3, optimistic | `/lost-update/fix/optimistic` | 57,000 | 55,000 or 52,000, the second user gets an error |
| Step 2 problem | `/optimistic-failure/problem` | 57,000 | 55,000 or 52,000, the second user gets an error |
| Step 2 fix, retry | `/optimistic-failure/fix/retry` | 57,000 | 57,000 |
| Step 3 problem | `/lock-wait/problem` | 57,000 | 57,000, but the Manager waits about 9.6 seconds |
| Step 3 fix, lock timeout | `/lock-wait/fix/timeout` | 57,000 | 55,000, the Manager stops waiting after 2,037 ms |
| Step 4 problem | `/deadlock/problem` | 57,000 for both | 55,000 for both (can also be 52,000), one user is cancelled |
| Step 4 fix, same lock order | `/deadlock/fix/same-order` | 57,000 for both | 57,000 for both |
| Step 5 problem | `/connection-pool/problem` | Priya sees her salary | Error after 3,026 ms, no free connection |
| Step 5 fix, short transaction | `/connection-pool/fix/short-transaction` | Priya sees her salary | Salary shown in 5 ms |
| Step 6 problem | `/stale-form/problem` | 57,000 | 52,000, no error |
| Step 6 fix, version from the screen | `/stale-form/fix/version` | 57,000 | 55,000, the Manager is rejected and must reload |
| Step 7 problem | `/duplicate-request/problem` | 55,000 | 60,000, no error |
| Step 7 fix, idempotency key | `/duplicate-request/fix/idempotency-key` | 55,000 | 55,000 |

## 1. What is this app?

Small Spring Boot apps for Java interview practice and for teaching students. Each one **creates a problem on purpose**, then fixes it. Open the problem URL, look at the salary, open the fix URL and compare.

Local practice only: no login, and `GET` URLs change data so everything runs from the browser.

**Main story:** Priya's salary is 50,000. HR gives +5,000 and her Manager gives +2,000 at the same time. The correct salary is 57,000.

## 2. The usual flow

1. Reset the salary to 50,000.
2. Start two threads, `hr` (+5,000) and `manager` (+2,000).
3. Each thread: **get employee → wait 1 second → calculate → save**.
4. Return `before`, `expected` and `actual`.

Later steps change this flow only where the problem needs it. Step 4 uses two rows, Step 5 uses a small connection pool, and Steps 6 and 7 have no threads. In Step 7, HR sends the same +5,000 twice, so the correct salary is 55,000.

### Lost update: what changes in each fix

| | Get employee | Calculate | Save | What changed? |
|---|---|---|---|---|
| **Problem** | `findById` | Java | `save()` | nothing |
| **Fix 1: Atomic** | `findById` | database | `addRaise()` | who calculates |
| **Fix 2: Pessimistic** | `findByIdWithLock` | Java | `save()` | the read takes a lock, held by one transaction |
| **Fix 3: Optimistic** | `findById` | Java | `save()` | the entity has `@Version` |

## 3. Steps

| Step | Problem | Fix | How it connects | Entity |
|---|---|---|---|---|
| **0. Setup** | - | - | Project, Docker, `Employee`, `DataLoader` | `Employee` |
| **1. Lost update** | One raise is lost | Atomic, pessimistic, optimistic | The main problem | `Employee`, `VersionedEmployee` |
| **2. Optimistic failure** | The second user gets an error | Retry, at most 3 times | Side effect of the optimistic lock | `VersionedEmployee` |
| **3. Lock wait** | The second user waits too long | Lock timeout | Side effect of the pessimistic lock | `Employee` |
| **4. Deadlock** | Two users lock two rows and block each other | Lock in the same order | Pessimistic lock with two rows | `Employee` |
| **5. Connection pool** | Long transactions use up all connections | Short transactions | Why waiting is costly | `Employee` |
| **6. Stale form** | An old screen overwrites new data | Send the version back from the screen | Lost update across two requests | `VersionedEmployee` |
| **7. Duplicate request** | A double click gives the raise twice | Idempotency key | Locking can't solve this one | `Employee`, `ProcessedRequest` |

### Progress

- [x] Step 0: setup
- [x] Step 1: problem
- [x] Step 1: fix 1, atomic
- [x] Step 1: fix 2, pessimistic
- [x] Step 1: fix 3, optimistic
- [x] Step 2: problem
- [x] Step 2: fix, retry
- [x] Step 3: problem
- [x] Step 3: fix, lock timeout
- [x] Step 4: problem
- [x] Step 4: fix, same lock order
- [x] Step 5: problem
- [x] Step 5: fix, short transaction
- [x] Step 6: problem
- [x] Step 6: fix, version from the screen
- [x] Step 7: problem
- [x] Step 7: fix, idempotency key

## 4. Coding notes

- Keep the code very simple. The concept comes first.
- Each problem has its own app, with its own controller and service. It has its own repository only when needed.
- All logic is in the service. The controller only calls it.
- Keep only the classes that the app needs. Add a new entity or DTO only when the step needs it.
- Write each fix by copying the problem method and changing only one idea.
- Method names: `create...Problem` and `fix...With...`.
- When threads must overlap, use `Thread.sleep(1000)` after the read. No `CountDownLatch`.
- Always call `join()` on both threads before reading the final salary.
- Use `@SneakyThrows` instead of `try/catch` for `InterruptedException`. It does not cover code inside a lambda, so a `TransactionTemplate` block with `Thread.sleep` needs a `try/catch`.
- `@Transactional` is ignored when a method is called from inside the same class. When read and save must be in one transaction, use `TransactionTemplate`.
- Response records go in the `dto` package. Use Lombok for entities.
- Put a heading comment above the problem and each fix. Use the same headings in the repository.
- Inside methods, add short comments only on the lines that cause or fix the current problem.
- No `System.out.println`, except the Manager's message in the Step 6 fix.
- Give full files when a file changes in many places.
- Notes are in `claude/Salary_Locking_Notes.md`. This file is only the project plan. When Rahul asks for an update, update both files.
- Write each note in very simple language: a small code snippet, short points, then **Fixed**, **New problem** and **Next**.

### Comments

On each service method (`Fix` only on fix methods):

```java
//Scenario : HR and Manager update the same salary at the same time
//Fix : ...
//What will happen : ...
//Result : ...
```

On each controller method, put the full URL and the reply above it.

## 5. Teaching method

For each part, one at a time:

1. **Story:** what HR and the Manager are doing
2. **Guess:** ask students what the final salary will be
3. **Code:** only the files for this part
4. **Run:** open the URL and compare `expected` with `actual`
5. **Why:** a small time table of both threads
6. **Compare:** the problem and the fix side by side
7. **Interview line:** one or two sentences

**Working rule:** one part at a time. Wait for the result, and move on only when Rahul says "next".

## 6. Tools and structure

Java 17, Spring Boot 4.2.1, Maven, Lombok, records, PostgreSQL 17 in Docker.

```
db-locking-practice/
├── document/
│   ├── docker-compose.yml      one database for all apps
│   └── Notes.md
├── 1-lost-update/
├── 2-optimistic-failure/
├── 3-lock-wait/
├── 4-deadlock/
├── 5-connection-pool/
├── 6-stale-form/
└── 7-duplicate-request/
```

Each app has its own `pom.xml`, `application.yaml`, main class and `DataLoader`, plus only the classes for its problem. All apps use the package `com.rahul.db_practice_locking`. Only the `artifactId` and the app name are different.

| App | Main classes |
|---|---|
| `1-lost-update` | `Employee`, `VersionedEmployee`, `SalaryResponse`, `LostUpdate...` |
| `2-optimistic-failure` | `VersionedEmployee`, `SalaryResponse`, `OptimisticFailure...` |
| `3-lock-wait` | `Employee`, `LockWaitResponse`, `LockWait...` |
| `4-deadlock` | `Employee`, `DeadlockResponse`, `Deadlock...` |
| `5-connection-pool` | `Employee`, `ConnectionPoolResponse`, `ConnectionPool...` |
| `6-stale-form` | `VersionedEmployee`, `SalaryResponse`, `SalaryScreen`, `StaleForm...` |
| `7-duplicate-request` | `Employee`, `SalaryResponse`, `DuplicateRequest...`, `ProcessedRequest` for the fix |

- `Employee` has no `@Version`. `VersionedEmployee` has the same fields plus `@Version`, in its own table.
- `DataLoader` in `4-deadlock` and `5-connection-pool` adds both Priya and Amit.

## 7. Settings

Database, the same in every app:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5433/db_practice_locking
    username: postgres
    password: postgres
```

Only in `5-connection-pool`, under `datasource`:

```yaml
    hikari:
      maximum-pool-size: 2       # default is 10, small here to show the problem
      connection-timeout: 3000   # default is 30 seconds
```

## 8. How to run

1. In the `document` folder: `docker compose up -d`
2. Start **one app at a time**. They all use port 8080 and the same database.
3. Open `http://localhost:8080` followed by the step's URL.

In IntelliJ, each app needs its own run configuration with the right module. Keep `-Duser.timezone=Asia/Kolkata` in the VM options.

If port 5433 is already used by another project, stop that container first.

## 9. Which lock to use in an interview

| Choice | Use when |
|---|---|
| Atomic update | A simple change, such as an increment |
| Optimistic (`@Version`) | Conflicts are rare. No lock is held while working |
| Pessimistic (`PESSIMISTIC_WRITE`) | Conflicts are frequent and repeating the work is costly |

Answer in four parts: the problem, how you found it, how you fixed it, and the trade-off.
