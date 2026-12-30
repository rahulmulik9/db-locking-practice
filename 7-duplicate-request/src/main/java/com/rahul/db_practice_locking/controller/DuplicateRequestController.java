package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.service.DuplicateRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

@RestController
@RequestMapping("/duplicate-request")
@RequiredArgsConstructor
public class DuplicateRequestController {

    private final DuplicateRequestService duplicateRequestService;

    // http://localhost:8080/duplicate-request/problem
    // {"before":50000,"expected":55000,"actual":60000}
    @GetMapping("/problem")
    public SalaryResponse createDuplicateRequestProblem() {
        return duplicateRequestService.createDuplicateRequestProblem();
    }

    // http://localhost:8080/duplicate-request/fix/idempotency-key
    // {"before":50000,"expected":55000,"actual":55000}
    @GetMapping("/fix/idempotency-key")
    public SalaryResponse fixDuplicateRequestWithIdempotencyKey() {
        String requestKey = UUID.randomUUID().toString();   //in real life, this key comes from the browser
        return duplicateRequestService.fixDuplicateRequestWithIdempotencyKey(requestKey);
    }
}