package com.rahul.db_practice_locking.repository;

import com.rahul.db_practice_locking.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectionPoolRepository extends JpaRepository<Employee, Long> {
}