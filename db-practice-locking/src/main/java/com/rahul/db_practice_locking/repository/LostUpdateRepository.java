package com.rahul.db_practice_locking.repository;

import com.rahul.db_practice_locking.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface LostUpdateRepository extends JpaRepository<Employee, Long> {

    // ===== PROBLEM: uses only findById() and save() =====

    // ===== FIX 1: ATOMIC UPDATE =====

    @Transactional
    @Modifying
    @Query("update Employee e set e.salary = e.salary + :raise where e.id = :id")
    void addRaise(@Param("id") Long id, @Param("raise") Integer raise);
}