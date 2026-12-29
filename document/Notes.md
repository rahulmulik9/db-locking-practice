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
