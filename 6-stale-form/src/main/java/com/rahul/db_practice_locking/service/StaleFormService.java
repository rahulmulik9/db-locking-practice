package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.entity.VersionedEmployee;
import com.rahul.db_practice_locking.repository.VersionedEmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaleFormService {

    private static final Long PRIYA_ID = 1L;

    private final VersionedEmployeeRepository versionedEmployeeRepository;

    // ===== PROBLEM: STALE FORM =====

    //Scenario : HR and Manager open the same edit screen, HR saves first, and the Manager saves later
    //What will happen : the Manager saves a salary calculated from his old screen
    //Result : HR's raise is lost with no error, even with @Version
    public SalaryResponse createStaleFormProblem() {
        VersionedEmployee priya = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        versionedEmployeeRepository.save(priya);

        Integer hrScreen = openScreen();
        Integer managerScreen = openScreen();

        saveScreen(hrScreen + 5000);
        saveScreen(managerScreen + 2000);   //the Manager's screen is old, it still shows 50,000

        Integer actual = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();
        return new SalaryResponse(50000, 57000, actual);
    }

    //Request 1 : the user opens the edit screen
    private Integer openScreen() {
        return versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();
    }

    //Request 2 : the user clicks Save
    private void saveScreen(Integer newSalary) {
        VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();   //reads the latest version, so the version check always passes
        employee.setSalary(newSalary);
        versionedEmployeeRepository.save(employee);
    }
}