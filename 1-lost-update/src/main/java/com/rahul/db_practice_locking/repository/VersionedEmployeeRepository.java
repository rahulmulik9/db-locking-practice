package com.rahul.db_practice_locking.repository;

import com.rahul.db_practice_locking.entity.VersionedEmployee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VersionedEmployeeRepository extends JpaRepository<VersionedEmployee, Long> {
}