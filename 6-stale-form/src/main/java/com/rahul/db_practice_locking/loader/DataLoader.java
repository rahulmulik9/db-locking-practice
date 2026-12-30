package com.rahul.db_practice_locking.loader;

import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.entity.VersionedEmployee;
import com.rahul.db_practice_locking.repository.EmployeeRepository;
import com.rahul.db_practice_locking.repository.VersionedEmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;
    private final VersionedEmployeeRepository versionedEmployeeRepository;

    @Override
    public void run(String... args) {
        if (employeeRepository.count() == 0) {
            employeeRepository.save(new Employee("Priya", 50000));
        }
        if (versionedEmployeeRepository.count() == 0) {
            versionedEmployeeRepository.save(new VersionedEmployee("Priya", 50000));
        }
    }
}