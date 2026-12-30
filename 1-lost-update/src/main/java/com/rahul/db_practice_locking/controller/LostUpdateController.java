package com.rahul.db_practice_locking.controller;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.service.LostUpdateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/lost-update")
@RequiredArgsConstructor
public class LostUpdateController {

    private final LostUpdateService lostUpdateService;

    // http://localhost:8080/lost-update/problem
    // {"before":50000,"expected":57000,"actual":52000}  actual can also be 55000
    @GetMapping("/problem")
    public SalaryResponse createLostUpdateProblem() {
        return lostUpdateService.createLostUpdateProblem();
    }

    // http://localhost:8080/lost-update/fix/atomic
    // {"before":50000,"expected":57000,"actual":57000}
    @GetMapping("/fix/atomic")
    public SalaryResponse fixLostUpdateWithAtomicUpdate() {
        return lostUpdateService.fixLostUpdateWithAtomicUpdate();
    }


    // http://localhost:8080/lost-update/fix/optimistic
    // {"before":50000,"expected":57000,"actual":55000}  actual can also be 52000, the other user gets an error
    //whoever gets the lock", it's update first
    @GetMapping("/fix/optimistic")
    public SalaryResponse fixLostUpdateWithOptimisticLock() {
        return lostUpdateService.fixLostUpdateWithOptimisticLock();
    }

    // http://localhost:8080/lost-update/fix/pessimistic
    // {"before":50000,"expected":57000,"actual":57000}
    @GetMapping("/fix/pessimistic")
    public SalaryResponse fixLostUpdateWithPessimisticLock() {
        return lostUpdateService.fixLostUpdateWithPessimisticLock();
    }
}