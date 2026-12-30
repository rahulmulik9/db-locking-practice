package com.rahul.db_practice_locking.service;

import com.rahul.db_practice_locking.dto.SalaryResponse;
import com.rahul.db_practice_locking.dto.SalaryScreen;
import com.rahul.db_practice_locking.entity.VersionedEmployee;
import com.rahul.db_practice_locking.repository.VersionedEmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaleFormService {

    private static final Long PRIYA_ID = 1L;

    private final VersionedEmployeeRepository versionedEmployeeRepository;

    // ===== PROBLEM: STALE FORM =====

    //Don't confuse this with 1-lost-update, fix 3 (optimistic lock). Both use @Version, but the result is different
    //
    //1-lost-update : the Manager saves his OLD object
    //  - HR and the Manager each have an object of Priya with version 1
    //  - HR saves 55,000, and the version becomes 2
    //  - the Manager saves 52,000 with version 1. 1 and 2 don't match, so he is NOT allowed
    //  - final salary is 55,000
    //
    //6-stale-form : the Manager saves a NEW object
    //  - HR and the Manager keep only the salary 50,000, not the object, there is only one object
    //  - HR saves 55,000, and the version becomes 2
    //  - the Manager clicks Save, and the code reads Priya again with version 2
    //  - 2 and 2 match, so he IS allowed. Final salary is 52,000, and HR's raise is lost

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




    // ===== FIX: VERSION FROM THE SCREEN =====

    //Scenario : HR and Manager open the same edit screen, HR saves first, and the Manager saves later
    //Fix : the screen keeps the version and sends it back with the new salary
    //What will happen : the Manager's version is old, so his save is rejected
    //Result : HR's raise is safe, and the Manager must open the screen again
    public SalaryResponse fixStaleFormWithVersion() {
        resetSalary();

        SalaryScreen hrScreen = openScreenWithVersion();
        SalaryScreen managerScreen = openScreenWithVersion();

        saveScreenWithVersion(hrScreen.salary() + 5000, hrScreen.version());
        try {
            saveScreenWithVersion(managerScreen.salary() + 2000, managerScreen.version());   //sends the old version
        } catch (ObjectOptimisticLockingFailureException e) {
            System.out.println("Manager: this record has changed, please open the screen again");
        }

        return new SalaryResponse(50000, 57000, getSalary());
    }

    //Request 1 : the user opens the edit screen
    private SalaryScreen openScreenWithVersion() {
        VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        return new SalaryScreen(employee.getSalary(), employee.getVersion());   //the version is kept too
    }

    //Request 2 : the user clicks Save
    private void saveScreenWithVersion(Integer newSalary, Long screenVersion) {
        VersionedEmployee employee = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        if (!employee.getVersion().equals(screenVersion)) {   //the screen is old, so stop here
            throw new ObjectOptimisticLockingFailureException(VersionedEmployee.class, PRIYA_ID);
        }
        employee.setSalary(newSalary);
        versionedEmployeeRepository.save(employee);
    }


    // ===== USED BY BOTH =====

    private void resetSalary() {
        VersionedEmployee priya = versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow();
        priya.setSalary(50000);
        versionedEmployeeRepository.save(priya);
    }

    private Integer getSalary() {
        return versionedEmployeeRepository.findById(PRIYA_ID).orElseThrow().getSalary();
    }
}