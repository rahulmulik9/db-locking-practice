package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.DuplicateRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DuplicateRequestService {

    private static final Long PRIYA_ID = 1L;

    private final DuplicateRequestRepository duplicateRequestRepository;
    private final TransactionTemplate transactionTemplate;

    // ===== PROBLEM: DUPLICATE REQUEST =====

    //Scenario : HR gives Priya one raise of 5,000, but double-clicks Save, so the same request comes twice
    //What will happen : both requests are valid, so the raise is added two times
    //Result : the salary is 60,000 with no error, even with the safe atomic update
    public SalaryResponse createDuplicateRequestProblem() {
        Employee priya = duplicateRequestRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        duplicateRequestRepository.save(priya);

        giveRaise(5000);   //first click
        giveRaise(5000);   //second click, the same request again

        Integer actual = duplicateRequestRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 55000, actual);
    }

    private void giveRaise(Integer raise) {
        duplicateRequestRepository.addRaise(PRIYA_ID, raise);   //nothing here tells us this raise was already given
    }


}