package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.LockWaitResponse;
import com.rahul.db_practice_locking.service.LockWaitService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/lock-wait")
@RequiredArgsConstructor
public class LockWaitController {

    private final LockWaitService lockWaitService;

    // http://localhost:8080/lock-wait/problem
    // {"before":50000,"expected":57000,"actual":57000,"managerWaitMillis":9500}  the wait time changes a little each run
    @GetMapping("/problem")
    public LockWaitResponse createLockWaitProblem() {
        return lockWaitService.createLockWaitProblem();
    }

    // http://localhost:8080/lock-wait/fix/timeout
    // {"before":50000,"expected":57000,"actual":55000,"managerWaitMillis":2000}  the Manager gets an error
    @GetMapping("/fix/timeout")
    public LockWaitResponse fixLockWaitWithTimeout() {
        return lockWaitService.fixLockWaitWithTimeout();
    }
}