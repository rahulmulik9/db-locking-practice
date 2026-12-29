package com.rahul.db_practice_locking.repository;

import com.rahul.db_practice_locking.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LostUpdateRepository extends JpaRepository<Employee, Long> {

    // ===== PROBLEM: uses only findById() and save() =====
}