package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.DeadlockResponse;
import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.DeadlockRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class DeadlockService {

    private static final Long PRIYA_ID = 1L;
    private static final Long AMIT_ID = 2L;

    private final DeadlockRepository deadlockRepository;
    private final TransactionTemplate transactionTemplate;

    //Scenario : HR and Manager update the same two salaries, but in opposite order
    //What will happen : each one locks one row and waits for the other row
    //Result : PostgreSQL cancels one of them, and those raises are lost
    @SneakyThrows
    public DeadlockResponse createDeadlockProblem() {
        resetSalary(PRIYA_ID);
        resetSalary(AMIT_ID);

        Thread hr = new Thread(() -> giveRaiseToBoth(PRIYA_ID, AMIT_ID, 5000), "hr");
        Thread manager = new Thread(() -> giveRaiseToBoth(AMIT_ID, PRIYA_ID, 2000), "manager");

        hr.start();
        manager.start();
        hr.join();
        manager.join();

        return new DeadlockResponse(50000, 57000, getSalary(PRIYA_ID), getSalary(AMIT_ID));
    }

    private void giveRaiseToBoth(Long firstId, Long secondId, Integer raise) {
        transactionTemplate.executeWithoutResult(status -> {
            Employee first = deadlockRepository.findByIdWithLock(firstId).orElseThrow();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            Employee second = deadlockRepository.findByIdWithLock(secondId).orElseThrow();

            first.setSalary(first.getSalary() + raise);
            second.setSalary(second.getSalary() + raise);
            deadlockRepository.save(first);
            deadlockRepository.save(second);
        });
    }

    private void resetSalary(Long id) {
        Employee employee = deadlockRepository.findById(id).orElseThrow();
        employee.setSalary(50000);
        deadlockRepository.save(employee);
    }

    private Integer getSalary(Long id) {
        return deadlockRepository.findById(id).orElseThrow().getSalary();
    }


    //Scenario : HR and Manager update the same two salaries at the same time
    //Fix : both lock the rows in the same order, Priya first and then Amit
    //What will happen : the second user waits at Priya, without holding any lock
    //Result : no deadlock, and all raises are saved
    @SneakyThrows
    public DeadlockResponse fixDeadlockWithSameLockOrder() {
        resetSalary(PRIYA_ID);
        resetSalary(AMIT_ID);

        //pass the ID in correct order if HR get Priya first then manager also get Priya first not Amit
        Thread hr = new Thread(() -> giveRaiseToBoth(PRIYA_ID, AMIT_ID, 5000), "hr");
        Thread manager = new Thread(() -> giveRaiseToBoth(PRIYA_ID, AMIT_ID, 2000), "manager");

        hr.start();
        manager.start();
        hr.join();
        manager.join();

        return new DeadlockResponse(50000, 57000, getSalary(PRIYA_ID), getSalary(AMIT_ID));
    }
}