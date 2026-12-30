package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.DeadlockResponse;
import com.rahul.db_practice_locking.service.DeadlockService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class DeadlockController {

    private final DeadlockService deadlockService;

    //http://localhost:8080/deadlock/problem
    //{"before":50000,"expected":57000,"priyaActual":55000,"amitActual":55000} (both can also be 52000)
    @GetMapping("/deadlock/problem")
    public DeadlockResponse createDeadlockProblem() {
        return deadlockService.createDeadlockProblem();
    }

    //http://localhost:8080/deadlock/fix/same-order
    //{"before":50000,"expected":57000,"priyaActual":57000,"amitActual":57000}
    @GetMapping("/deadlock/fix/same-order")
    public DeadlockResponse fixDeadlockWithSameLockOrder() {
        return deadlockService.fixDeadlockWithSameLockOrder();
    }

}