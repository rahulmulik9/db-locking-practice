package com.rahul.db_practice_locking.loader;

import com.rahul.db_practice_locking.entity.Employee;
import com.rahul.db_practice_locking.repository.DuplicateRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final DuplicateRequestRepository duplicateRequestRepository;

    @Override
    public void run(String... args) {
        if (duplicateRequestRepository.count() == 0) {
            duplicateRequestRepository.save(new Employee("Priya", 50000));
        }
    }
}