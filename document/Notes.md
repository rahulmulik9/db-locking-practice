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
- The limit is only for waiting. The first thread can still work for 10 seconds.
- `set local` works only for this transaction.

✅ **Fixed:** nobody waits forever.

❌ **New problem:** the second user gets an error, and their raise is not saved. They must try again later.

➡️ **Next:** what happens when two users lock two rows? Deadlock.

---

## Remember

- **Atomic:** the database calculates.
- **Pessimistic:** the second user **waits**.
- **Optimistic:** the second user gets an **error**, so we retry.
- `@Lock` takes the lock, and the transaction keeps it.
- **Lock timeout:** wait at most 2 seconds, then get an error.