package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.LostUpdateRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LostUpdateService {

    private static final Long PRIYA_ID = 1L;

    private final LostUpdateRepository lostUpdateRepository;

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
}