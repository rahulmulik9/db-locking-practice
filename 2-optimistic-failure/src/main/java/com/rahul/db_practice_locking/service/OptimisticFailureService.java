package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.entity.VersionedEmployee;
import com.rahul.db_practice_locking.repository.VersionedEmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@Service
@RequiredArgsConstructor
public class OptimisticFailureService {

    private static final Long PRIYA_ID = 1L;

    private final VersionedEmployeeRepository versionedEmployeeRepository;

    // ===== PROBLEM: OPTIMISTIC FAILURE =====

    //Scenario : HR and Manager update the same salary at the same time, with @Version
    //What will happen : the second save gets an error and nobody tries again
    //Result : one raise is never given
    @SneakyThrows
    public SalaryResponse createOptimisticFailureProblem() {
        VersionedEmployee priya = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        versionedEmployeeRepository.save(priya);

        Thread hr = new Thread(() -> giveRaise(5000), "hr");
        Thread manager = new Thread(() -> giveRaise(2000), "manager");
        hr.start();
        manager.start();
        hr.join();
        manager.join();

        Integer actual = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }

    @SneakyThrows
    private void giveRaise(Integer raise) {
        VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        Thread.sleep(1000);
        employee.setSalary(employee.getSalary() + raise);
        versionedEmployeeRepository.save(employee);
    }



    // ===== FIX: RETRY =====

    //Scenario : HR and Manager update the same salary at the same time, with @Version
    //Fix : when the save fails, read, calculate and save again, at most 3 tries
    //What will happen : the second user gets the latest salary and version on the next try
    //Result : both raises are saved
    @SneakyThrows
    public SalaryResponse fixOptimisticFailureWithRetry() {
        VersionedEmployee priya = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        versionedEmployeeRepository.save(priya);

        Thread hr = new Thread(() -> giveRaiseWithRetry(5000), "hr");
        Thread manager = new Thread(() -> giveRaiseWithRetry(2000), "manager");
        hr.start();
        manager.start();
        hr.join();
        manager.join();

        Integer actual = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }

    //Calls giveRaise again when the version is old. After 3 failed tries, the error is thrown
    private void giveRaiseWithRetry(Integer raise) {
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
    }
}