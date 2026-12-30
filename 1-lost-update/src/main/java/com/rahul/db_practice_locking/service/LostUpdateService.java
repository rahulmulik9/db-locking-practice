package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.entity.VersionedEmployee;
import com.rahul.db_practice_locking.repository.LostUpdateRepository;
import com.rahul.db_practice_locking.repository.VersionedEmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LostUpdateService {

    private static final Long PRIYA_ID = 1L;

    private final LostUpdateRepository lostUpdateRepository;
    private final TransactionTemplate transactionTemplate;
    private final VersionedEmployeeRepository versionedEmployeeRepository;

    // ===== PROBLEM: LOST UPDATE =====

    //Scenario : HR and Manager update the same salary at the same time
    //What will happen : both read 50,000, so the last save overwrites the first one
    //Result : one raise is lost
    @SneakyThrows
    public SalaryResponse createLostUpdateProblem() {
        Employee priya = lostUpdateRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        lostUpdateRepository.save(priya);

        Thread hr = new Thread(() -> giveRaise(5000), "hr");
        Thread manager = new Thread(() -> giveRaise(2000), "manager");
        hr.start();
        manager.start();
        hr.join();
        manager.join();

        Integer actual = lostUpdateRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }

    @SneakyThrows
    private void giveRaise(Integer raise) {
        Employee employee = lostUpdateRepository.findById(PRIYA_ID).orElseThrow();
        Thread.sleep(1000);
        employee.setSalary(employee.getSalary() + raise);
        lostUpdateRepository.save(employee);
    }


    // ===== FIX 1: ATOMIC UPDATE =====

    //Scenario : HR and Manager update the same salary at the same time
    //Fix : the database calculates the new salary, not Java
    //What will happen : the second update waits, then adds to the latest salary
    //Result : both raises are saved
    @SneakyThrows
    public SalaryResponse fixLostUpdateWithAtomicUpdate() {
        Employee priya = lostUpdateRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        lostUpdateRepository.save(priya);

        Thread hr = new Thread(() -> giveRaiseWithAtomicUpdate(5000), "hr");
        Thread manager = new Thread(() -> giveRaiseWithAtomicUpdate(2000), "manager");
        hr.start();
        manager.start();
        hr.join();
        manager.join();

        Integer actual = lostUpdateRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }

    @SneakyThrows
    private void giveRaiseWithAtomicUpdate(Integer raise) {
        Employee employee = lostUpdateRepository.findById(PRIYA_ID).orElseThrow();
        Thread.sleep(1000);
        lostUpdateRepository.addRaise(employee.getId(), raise);
    }


    // ===== FIX 2: PESSIMISTIC LOCK =====

    //Scenario : HR and Manager update the same salary at the same time
    //Fix : lock the row when reading it, and keep the lock until the save is committed
    //What will happen : the second user waits at the read, then gets the latest salary
    //Result : both raises are saved, but the second user waits
    @SneakyThrows
    public SalaryResponse fixLostUpdateWithPessimisticLock() {
        Employee priya = lostUpdateRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        lostUpdateRepository.save(priya);

        Thread hr = new Thread(() -> giveRaiseWithPessimisticLock(5000), "hr");
        Thread manager = new Thread(() -> giveRaiseWithPessimisticLock(2000), "manager");
        hr.start();
        manager.start();
        hr.join();
        manager.join();

        Integer actual = lostUpdateRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }


    //Runs in one transaction. findByIdWithLock locks the row until that transaction commits or rolls back
    private void giveRaiseWithPessimisticLock(Integer raise) {
        transactionTemplate.executeWithoutResult(status -> {
            Employee employee = lostUpdateRepository.findByIdWithLock(PRIYA_ID).orElseThrow();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            employee.setSalary(employee.getSalary() + raise);
            lostUpdateRepository.save(employee);
        });
    }


    // ===== FIX 3: OPTIMISTIC LOCK =====

    //Scenario : HR and Manager update the same salary at the same time
    //Fix : @Version checks that nobody changed the row after we read it
    //What will happen : the first save works, the second save gets an error
    //Result : no silent overwrite, but the second raise must be tried again
    @SneakyThrows
    public SalaryResponse fixLostUpdateWithOptimisticLock() {
        VersionedEmployee priya = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        versionedEmployeeRepository.save(priya);

        Thread hr = new Thread(() -> giveRaiseWithOptimisticLock(5000), "hr");
        Thread manager = new Thread(() -> giveRaiseWithOptimisticLock(2000), "manager");
        hr.start();
        manager.start();
        hr.join();
        manager.join();

        Integer actual = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }

    @SneakyThrows
    private void giveRaiseWithOptimisticLock(Integer raise) {
        VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        Thread.sleep(1000);
        employee.setSalary(employee.getSalary() + raise);
        versionedEmployeeRepository.save(employee);
    }
}