package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.service.OptimisticFailureService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/optimistic-failure")
@RequiredArgsConstructor
public class OptimisticFailureController {

    private final OptimisticFailureService optimisticFailureService;

    // http://localhost:8080/optimistic-failure/problem
    // {"before":50000,"expected":57000,"actual":55000}  actual can also be 52000
    //who ever get first lock will update other discard
    @GetMapping("/problem")
    public SalaryResponse createOptimisticFailureProblem() {
        return optimisticFailureService.createOptimisticFailureProblem();
    }


    // http://localhost:8080/optimistic-failure/fix/retry
    // {"before":50000,"expected":57000,"actual":57000}
    @GetMapping("/fix/retry")
    public SalaryResponse fixOptimisticFailureWithRetry() {
        return optimisticFailureService.fixOptimisticFailureWithRetry();
    }
}