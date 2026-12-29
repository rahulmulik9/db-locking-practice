package com.rahul.db_practice_locking.loader;

import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;

    @Override
    public void run(String... args) {
        // Add Priya only when the table is empty
        if (employeeRepository.count() == 0) {
            employeeRepository.save(new Employee("Priya", 50000));
        }
    }
}