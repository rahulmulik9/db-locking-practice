## Note: Why does the atomic update work?

A single `UPDATE` statement in the database is always **atomic**. While one thread is updating a row, another thread that wants to update the same row must wait.

### So why did the problem code lose a raise?

It also runs an `UPDATE`, but look closely at what it sends.

**Problem: fetch first, then save separately**

1. Both threads fetch the salary, so both have their own copy of 50,000.
2. Java calculates the new salary from that old copy.
3. Each thread sends a fixed number, so the last save overwrites the first one.

```sql
update employee set salary = 52000 where id = 1;
```

**Fix 1: only say "add X"**

1. The first thread updates the row, and the second thread waits.
2. The first update is committed, so the salary is now 50,000 + X.
3. The second thread uses this latest salary and adds its own raise.

```sql
update employee set salary = salary + 2000 where id = 1;
```


---

---

---
## Note: Pessimistic lock

- `findByIdWithLock()` locks the row when we read it.
- `transactionTemplate.executeWithoutResult` keeps the transaction open until the block completes.
- The lock is released when the transaction commits or rolls back, not at `save()`.
- The second thread waits at the read, then gets the latest salary.

**50,000 → 55,000 → 57,000**

**Trade-off:** the second user has to wait, so keep the transaction short.
---

---

---

## Note: Optimistic lock

- `@Version` adds a version number to each row. No lock is held while working.
- The save checks the version: `where id = ? and version = ?`.
- When someone saves first, the version also changes, for example from 1 to 2.
- If another user still has the old copy with version 1, their save finds no matching row. They get `ObjectOptimisticLockingFailureException`.
- This stops the silent overwrite, but the second user must try again.

**Trade-off:** nobody waits while working, but the second user gets an error and has to repeat the work.
---

---

---

## Note: Retry after an optimistic lock failure

- With an optimistic lock, the second user's save fails because their version is old.
- The fix is to do the whole flow again: read, calculate and save.
- Calling only `save()` again with the same object fails, because it still has the old version.
- Limit the retries, for example to 3 tries, then show the error.

**50,000 → 55,000 → 57,000**

**Trade-off:** the work is repeated. If conflicts happen often, use an atomic update or a pessimistic lock.

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

---

