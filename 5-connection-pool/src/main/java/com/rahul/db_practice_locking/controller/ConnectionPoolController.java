package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.ConnectionPoolResponse;
import com.rahul.db_practice_locking.service.ConnectionPoolService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/connection-pool")
@RequiredArgsConstructor
public class ConnectionPoolController {

    private final ConnectionPoolService connectionPoolService;

    // http://localhost:8080/connection-pool/problem
    // {"priyaActual":55000,"amitActual":52000,"viewResult":"Error: no free connection","viewWaitMillis":3000}  the wait time changes a little each run
    @GetMapping("/problem")
    public ConnectionPoolResponse createConnectionPoolProblem() {
        return connectionPoolService.createConnectionPoolProblem();
    }

    // http://localhost:8080/connection-pool/fix/short-transaction
    // {"priyaActual":55000,"amitActual":52000,"viewResult":"Salary is 55000","viewWaitMillis":5}  the wait time changes a little each run
    @GetMapping("/fix/short-transaction")
    public ConnectionPoolResponse fixConnectionPoolWithShortTransaction() {
        return connectionPoolService.fixConnectionPoolWithShortTransaction();
    }
}