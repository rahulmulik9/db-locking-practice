package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.LockWaitResponse;
import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.LockWaitRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LockWaitService {

    private static final Long PRIYA_ID = 1L;

    private final LockWaitRepository lockWaitRepository;
    private final TransactionTemplate transactionTemplate;

    // ===== PROBLEM: LOCK WAIT =====

    //Scenario : HR locks the row and works for 10 seconds, then the Manager wants the same row
    //What will happen : the Manager waits until HR commits
    //Result : the salary is correct, but the Manager waits too long
    @SneakyThrows
    public LockWaitResponse createLockWaitProblem() {
        Employee priya = lockWaitRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        lockWaitRepository.save(priya);

        Thread hr = new Thread(() -> giveRaise(5000, 10000), "hr");
        Thread manager = new Thread(() -> giveRaise(2000, 0), "manager");
        hr.start();
        Thread.sleep(500);

        long start = System.currentTimeMillis();
        manager.start();
        manager.join();
        long managerWaitMillis = System.currentTimeMillis() - start;
        hr.join();

        Integer actual = lockWaitRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new LockWaitResponse(50000, 57000, actual, managerWaitMillis);
    }

    //Runs in one transaction. workMillis is how long the user keeps the lock
    private void giveRaise(Integer raise, long workMillis) {
        transactionTemplate.executeWithoutResult(status -> {
            Employee employee = lockWaitRepository.findByIdWithLock(PRIYA_ID).orElseThrow();
            try {
                Thread.sleep(workMillis);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            employee.setSalary(employee.getSalary() + raise);
            lockWaitRepository.save(employee);
        });
    }



    // ===== FIX: LOCK TIMEOUT =====

    //Scenario : HR locks the row and works for 10 seconds, then the Manager wants the same row
    //Fix : wait at most 2 seconds for the lock
    //What will happen : the Manager gets an error after 2 seconds
    //Result : nobody waits forever, but the Manager must try again later
    @SneakyThrows
    public LockWaitResponse fixLockWaitWithTimeout() {
        Employee priya = lockWaitRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        lockWaitRepository.save(priya);

        Thread hr = new Thread(() -> giveRaiseWithLockTimeout(5000, 10000), "hr");
        Thread manager = new Thread(() -> giveRaiseWithLockTimeout(2000, 0), "manager");
        hr.start();
        Thread.sleep(500);

        long start = System.currentTimeMillis();
        manager.start();
        manager.join();
        long managerWaitMillis = System.currentTimeMillis() - start;
        hr.join();

        Integer actual = lockWaitRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new LockWaitResponse(50000, 57000, actual, managerWaitMillis);
    }

    //setLockTimeout works only for this transaction, so it must run before findByIdWithLock
    private void giveRaiseWithLockTimeout(Integer raise, long workMillis) {
        transactionTemplate.executeWithoutResult(status -> {
            lockWaitRepository.setLockTimeout();
            Employee employee = lockWaitRepository.findByIdWithLock(PRIYA_ID).orElseThrow();
            try {
                Thread.sleep(workMillis);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            employee.setSalary(employee.getSalary() + raise);
            lockWaitRepository.save(employee);
        });
    }
}