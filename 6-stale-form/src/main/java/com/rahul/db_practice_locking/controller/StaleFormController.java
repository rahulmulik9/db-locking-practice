package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.service.StaleFormService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/stale-form")
@RequiredArgsConstructor
public class StaleFormController {

    private final StaleFormService staleFormService;

    // http://localhost:8080/stale-form/problem
    // {"before":50000,"expected":57000,"actual":52000}  always 52000, because the Manager saves last
    @GetMapping("/problem")
    public SalaryResponse createStaleFormProblem() {
        return staleFormService.createStaleFormProblem();
    }
}