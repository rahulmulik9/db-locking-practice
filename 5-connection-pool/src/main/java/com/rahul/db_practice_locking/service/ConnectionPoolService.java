package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.ConnectionPoolResponse;
import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.ConnectionPoolRepository;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class ConnectionPoolService {

    private static final Long PRIYA_ID = 1L;
    private static final Long AMIT_ID = 2L;

    private final ConnectionPoolRepository connectionPoolRepository;
    private final TransactionTemplate transactionTemplate;

    //Scenario : HR and Manager each send a slow email inside a transaction, and Priya views her salary
    //What will happen : the two transactions hold both connections for 5 seconds
    //Result : Priya can't get a connection, so she gets an error after 3 seconds
    @SneakyThrows
    public ConnectionPoolResponse createConnectionPoolProblem() {
        resetSalary(PRIYA_ID);
        resetSalary(AMIT_ID);

        Thread hr = new Thread(() -> giveRaise(PRIYA_ID, 5000), "hr");
        Thread manager = new Thread(() -> giveRaise(AMIT_ID, 2000), "manager");
        hr.start();
        manager.start();
        Thread.sleep(500);

        long start = System.currentTimeMillis();
        String viewResult = viewSalary();    //third request for a connection, and the pool has only 2.
        long viewWaitMillis = System.currentTimeMillis() - start;

        hr.join();
        manager.join();

        return new ConnectionPoolResponse(getSalary(PRIYA_ID), getSalary(AMIT_ID), viewResult, viewWaitMillis);
    }

    //Thread.sleep(5000) is the slow email. It runs inside the transaction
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

    private String viewSalary() {
        try {
            return "Salary is " + getSalary(PRIYA_ID);
        } catch (Exception e) {
            return "Error: no free connection";
        }
    }

    private void resetSalary(Long id) {
        Employee employee = connectionPoolRepository.findById(id).orElseThrow();
        employee.setSalary(50000);
        connectionPoolRepository.save(employee);
    }

    private Integer getSalary(Long id) {
        return connectionPoolRepository.findById(id).orElseThrow().getSalary();
    }




    //Scenario : HR and Manager each send a slow email, and Priya views her salary
    //Fix : only the database work is in the transaction, the email is sent after it
    //What will happen : each connection is returned in a few milliseconds
    //Result : Priya sees her salary immediately
    @SneakyThrows
    public ConnectionPoolResponse fixConnectionPoolWithShortTransaction() {
        resetSalary(PRIYA_ID);
        resetSalary(AMIT_ID);

        Thread hr = new Thread(() -> giveRaiseWithShortTransaction(PRIYA_ID, 5000), "hr");
        Thread manager = new Thread(() -> giveRaiseWithShortTransaction(AMIT_ID, 2000), "manager");
        hr.start();
        manager.start();
        Thread.sleep(500);

        long start = System.currentTimeMillis();
        String viewResult = viewSalary();
        long viewWaitMillis = System.currentTimeMillis() - start;

        hr.join();
        manager.join();

        return new ConnectionPoolResponse(getSalary(PRIYA_ID), getSalary(AMIT_ID), viewResult, viewWaitMillis);
    }

    //Thread.sleep(5000) is the slow email. It runs after the transaction
    @SneakyThrows
    private void giveRaiseWithShortTransaction(Long id, Integer raise) {
        transactionTemplate.executeWithoutResult(status -> {
            Employee employee = connectionPoolRepository.findById(id).orElseThrow();
            employee.setSalary(employee.getSalary() + raise);
            connectionPoolRepository.save(employee);
        });   //transaction commits here, and the connection goes back to the pool
        Thread.sleep(5000);   //slow email after the transaction, no connection is held
    }
}