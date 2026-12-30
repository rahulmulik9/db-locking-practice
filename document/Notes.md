# Notes: two users update the same salary

Priya's salary is 50,000. HR adds 5,000 and the Manager adds 2,000 at the same time. The correct salary is 57,000.

| Note | What it fixes | New problem |
|---|---|---|
| 1. Atomic update | No raise is lost | Only for simple changes |
| 2. Pessimistic lock | Java can calculate safely | Second user waits |
| 3. Optimistic lock | Nobody waits while working | Second user gets an error |
| 4. Retry | Second user's raise is saved | Work is repeated |
| 5. Lock wait | Not a fix. It is the problem from note 2 | No time limit on the wait |
| 6. Lock timeout | Nobody waits forever | Second user gets an error |
| 7. Deadlock, same lock order | Two users don't block each other | Second user still waits |
| 8. Connection pool, short transaction | Connections are returned quickly | A failed email can't undo the raise |
| 9. Stale form, version from the screen | An old screen can't overwrite new data | The user must open the screen again |
| 10. Duplicate request, idempotency key | A double click gives the raise only once | Old keys must be deleted from time to time |

---

## The first problem: lost update

```java
Employee employee = lostUpdateRepository.findById(PRIYA_ID).orElseThrow();
employee.setSalary(employee.getSalary() + raise);
lostUpdateRepository.save(employee);
```

- Both threads fetch the salary, so both have their own copy of 50,000.
- Java calculates from that old copy and sends a fixed number:

```sql
update employee set salary = 52000 where id = 1;
```

❌ **Problem:** the last save overwrites the first one. One raise is lost, with no error.

---

## 1. Atomic update

```java
@Transactional
@Modifying
@Query("update Employee e set e.salary = e.salary + :raise where e.id = :id")
void addRaise(@Param("id") Long id, @Param("raise") Integer raise);
```

- We do not send a final number. We only say "add X", and the database calculates.
- While one thread updates the row, the other update waits for a very short time.
- Then it adds its raise to the latest salary.

✅ **Fixed:** both raises are saved. 50,000 → 55,000 → 57,000

❌ **New problem:** it is good only for simple changes, like adding a number. If Java must check many rules first, it is not enough.

➡️ **Next:** lock the row, so Java can calculate safely.

---

## 2. Pessimistic lock

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select e from Employee e where e.id = :id")
Optional<Employee> findByIdWithLock(@Param("id") Long id);
```

- `findByIdWithLock()` locks the row when we read it.
- The second thread waits at this read, then gets the latest salary.
- `transactionTemplate.executeWithoutResult` keeps the transaction open until the block completes.
- The lock is released when the transaction commits or rolls back, not at `save()`.

✅ **Fixed:** Java can calculate, and both raises are saved. 50,000 → 55,000 → 57,000

❌ **New problem:** the second user has to wait (see note 5).

➡️ **Next:** can we work without locking the row?

---

## 3. Optimistic lock

```java
@Version
private Long version;
```

- Each row has a version number. Nobody locks the row while working.
- The first save changes the version, for example from 1 to 2.
- The second user still has version 1, so their save finds no matching row.
- We did not write a query for this. JPA adds the version check when we call `save()`:

```sql
update versioned_employee set name = ?, salary = ?, version = ? where id = ? and version = ?
```

✅ **Fixed:** nobody waits while working, and no raise is lost silently.

❌ **New problem:** the second user gets `ObjectOptimisticLockingFailureException`, and their raise is not saved.

➡️ **Next:** try again.

---

## 4. Retry

```java
for (int attempt = 1; attempt <= 3; attempt++) {
    try {
        giveRaise(raise);
        return;
    } catch (ObjectOptimisticLockingFailureException e) {
        if (attempt == 3) {
            throw e;
        }
    }
}
```

- When the save fails, do everything again: read, calculate and save.
- Calling only `save()` again fails, because the object still has the old version.
- Try at most 3 times, then show the error.
- JPA does not retry. This is our own Java code.

✅ **Fixed:** both raises are saved. 50,000 → 55,000 → 57,000

❌ **New problem:** the work is repeated. If many users update the same row, use an atomic update or a pessimistic lock.

➡️ **Next:** go back to the pessimistic lock and look at its waiting problem.

---

## 5. Lock wait (the problem from note 2)

- HR locks the row and works for 10 seconds.
- The Manager waits at `findByIdWithLock()` until HR's transaction commits or rolls back.
- In our test, the Manager waited 9,655 ms.
- A normal `findById()` takes no lock, so it does not wait.

✅ **Good:** the salary is correct, 57,000.

❌ **Problem:** there is no time limit by default. If the first thread never finishes, the second one can wait forever.

➡️ **Next:** lock timeout.

---

## 6. Lock timeout

```java
@Modifying
@Query(value = "set local lock_timeout = '2s'", nativeQuery = true)
void setLockTimeout();
```

- We call `setLockTimeout()` before `findByIdWithLock()`, in the same transaction.
- The second thread waits **at most 2 seconds** for the lock.
- If the lock is released within 2 seconds, it gets the lock immediately and continues.
- If not, it gets an error and stops waiting. It does not try again by itself.
- In our test, the Manager stopped waiting after 2,037 ms, and the salary was 55,000.
- The limit is only for waiting. The first thread can still work for 10 seconds.
- `set local` works only for this transaction.

✅ **Fixed:** nobody waits forever.

❌ **New problem:** the second user gets an error, and their raise is not saved. They must try again later.

➡️ **Next:** what happens when two users lock two rows? Deadlock.

---

## 7. Deadlock

Priya and Amit both have 50,000. HR gives both +5,000, and the Manager gives both +2,000.

```java
giveRaiseToBoth(PRIYA_ID, AMIT_ID, 5000)   // HR
giveRaiseToBoth(AMIT_ID, PRIYA_ID, 2000)   // Manager, problem
giveRaiseToBoth(PRIYA_ID, AMIT_ID, 2000)   // Manager, fix
```

- The first id is the row that is locked first.
- **Problem:** HR locks Priya and wants Amit. The Manager locks Amit and wants Priya. Both are stuck.
- PostgreSQL finds the deadlock after about 1 second and cancels one of them. Both of that user's raises are lost.
- In our test, both salaries were 55,000, so the Manager was cancelled.
- **Fix:** both lock Priya first, then Amit. The second user waits at Priya and holds nothing.

✅ **Fixed:** no deadlock, and all raises are saved. Both salaries are 57,000.

❌ **New problem:** the second user still waits.

➡️ **Next:** why is waiting costly? Connection pool.

---

## 8. Connection pool

The pool has only 2 connections. HR and the Manager each give a raise and send a slow email (5 seconds). Priya only wants to view her salary.

**Problem: the email is inside the transaction**

```java
private void giveRaise(Long id, Integer raise) {
    transactionTemplate.executeWithoutResult(status -> {
        Employee employee = connectionPoolRepository.findById(id).orElseThrow();
        employee.setSalary(employee.getSalary() + raise);
        connectionPoolRepository.save(employee);
        try {
            Thread.sleep(5000);  // slow email inside the transaction, so the connection is held for 5 seconds
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    });
}
```

**Fix: the email is after the transaction**

```java
@SneakyThrows
private void giveRaiseWithShortTransaction(Long id, Integer raise) {
    transactionTemplate.executeWithoutResult(status -> {
        Employee employee = connectionPoolRepository.findById(id).orElseThrow();
        employee.setSalary(employee.getSalary() + raise);
        connectionPoolRepository.save(employee);
    });                   // transaction commits here, and the connection goes back to the pool
    Thread.sleep(5000);   // slow email after the transaction, no connection is held
}
```

**Priya's view: the third request for a connection (same code in both)**

```java
private String viewSalary() {
    try {
        return "Salary is " + getSalary(PRIYA_ID);
    } catch (Exception e) {
        return "Error: no free connection";
    }
}
```

- A transaction keeps its connection until it ends.
- **Problem:** the email is inside the transaction, so both connections are busy for 5 seconds. Priya's request is the third one. In our test, she got an error after 3,026 ms.
- **Fix:** send the email after the transaction. In our test, Priya saw her salary in 5 ms.
- The connection is returned to the pool, not closed.
- `maximum-pool-size` is how many connections the app can use at once.
- `connection-timeout` is how long a thread waits for a free connection. `lock_timeout` is how long it waits for a locked row.

✅ **Fixed:** connections are free again in a few milliseconds.

❌ **New problem:** if the email fails, the raise is already saved. The email must be tried again separately.

➡️ **Next:** an old screen overwrites new data. Stale form.

---

## 9. Stale form

HR and the Manager open the same edit screen, and both see 50,000. HR saves 55,000. Later, the Manager saves 52,000 from his old screen.

"Screen" means the edit page in the user's browser. Opening it and clicking Save are two separate requests.

**Problem: only the salary is kept**

```java
private Integer openScreen() {
    return versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();   // the version is lost
}

private void saveScreen(Integer newSalary) {
    VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();   // reads the latest version, so the version check always passes
    employee.setSalary(newSalary);
    versionedEmployeeRepository.save(employee);
}
```

In our test, the salary was 52,000. HR's raise was lost with no error, even with `@Version`.

### Don't confuse this with note 3 (optimistic lock)

Both use `@Version`, but the result is different. The version numbers are examples.

**1-lost-update: the Manager saves his OLD object**

- HR and the Manager each have an object of Priya with version 1.
- HR saves 55,000, and the version becomes 2.
- The Manager saves 52,000 with version 1. 1 and 2 don't match, so he is **not allowed**.
- Final salary is 55,000.

**6-stale-form: the Manager saves a NEW object**

- HR and the Manager keep only the salary 50,000, not the object or the version.
- There is only one row in the database, but each save reads it into a new object.
- HR saves 55,000, and the version becomes 2.
- The Manager clicks Save, and the code reads Priya again with version 2.
- 2 and 2 match, so he **is allowed**. Final salary is 52,000, and HR's raise is lost.

**Fix: the screen keeps the version too**

```java
private SalaryScreen openScreenWithVersion() {
    VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
    return new SalaryScreen(employee.getSalary(), employee.getVersion());   // the version is kept too
}

private void saveScreenWithVersion(Integer newSalary, Long screenVersion) {
    VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
    if (!employee.getVersion().equals(screenVersion)) {   // the screen is old, so stop here
        throw new ObjectOptimisticLockingFailureException(VersionedEmployee.class, PRIYA_ID);
    }
    employee.setSalary(newSalary);
    versionedEmployeeRepository.save(employee);
}
```

- The Manager sends 52,000 with version 1. The database has version 2, so he is not allowed. The salary stays 55,000.
- `@Version` increases the number. We carry the old number and compare it.

✅ **Fixed:** an old screen can't overwrite new data.

❌ **New problem:** the Manager must open the screen again and enter his change again.

➡️ **Next:** a double click gives the raise twice. Duplicate request.

---

## 10. Duplicate request

HR gives Priya **one** raise of 5,000, but double-clicks Save. The same request comes twice. The correct salary is 55,000.

**Problem: the same raise runs two times**

```java
giveRaise(5000);   // first click:  50,000 → 55,000
giveRaise(5000);   // second click: 55,000 → 60,000
```

- Both requests look the same, so the app doesn't know that the second one is a repeat.
- In our test, the salary was 60,000 with no error, even with the safe atomic update.
- A lock can't fix this. It only makes the second request wait, and then the raise is added again.

**Fix: both clicks send the same key**

```java
@Id
private String requestKey;   // primary key, so the same key can't be saved twice
```

```java
@Modifying
@Query(value = "insert into processed_request (request_key) values (:requestKey) on conflict do nothing", nativeQuery = true)
int saveRequestKey(@Param("requestKey") String requestKey);
```

```java
private void giveRaiseWithIdempotencyKey(Integer raise, String requestKey) {
    transactionTemplate.executeWithoutResult(status -> {
        int saved = duplicateRequestRepository.saveRequestKey(requestKey);
        if (saved == 0) {   // this request was already processed, so stop here
            return;
        }
        duplicateRequestRepository.addRaise(PRIYA_ID, raise);
    });
}
```

- `saveRequestKey()` returns the number of inserted rows: **1** for a new key, **0** if the key is already there.
- Without `on conflict do nothing`, the second click gets a duplicate key error, not 0.
- The key and the raise are in one transaction. If the raise fails, the key is rolled back too, so HR can try again.
- Don't check with `existsById()` first. If both clicks come at the same moment, both can see "no key".
- In our test, the salary was 55,000.

**Who makes the key?**

- In our app, the controller makes one key with `UUID.randomUUID()`, and one URL call plays both clicks.
- In real life, each click calls the controller separately. So the browser makes the key once, when the screen opens, and sends it with every click.
- If the server made a new key on each call, the keys would be different, and the raise would be added twice.

### Don't confuse this with the first problem (lost update)

- **Lost update:** two **different** raises, and one is **missing**. We must save both.
- **Duplicate request:** the **same** raise comes twice, and one is **extra**. We must save only one.

✅ **Fixed:** the raise is added only once. 50,000 → 55,000

❌ **New problem:** the keys table keeps growing, so old keys must be deleted from time to time.

---

## Remember

- **Atomic:** the database calculates.
- **Pessimistic:** the second user **waits**.
- **Optimistic:** the second user gets an **error**, so we retry.
- `@Lock` takes the lock, and the transaction keeps it.
- **Lock timeout:** wait at most 2 seconds, then get an error.
- **Deadlock:** always lock rows in the same order.
- **Connection pool:** keep transactions short, and do slow work outside them.
- **Stale form:** send the version to the screen, and compare it when the user saves.
- **Duplicate request:** send the same key with every repeat, and save the key and the raise together.