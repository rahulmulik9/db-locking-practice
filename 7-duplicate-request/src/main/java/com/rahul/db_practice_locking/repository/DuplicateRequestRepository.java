package com.rahul.db_practice_locking.repository;

import com.rahul.db_practice_locking.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface DuplicateRequestRepository extends JpaRepository<Employee, Long> {

    // ===== PROBLEM: DUPLICATE REQUEST =====

    @Transactional
    @Modifying
    @Query("update Employee e set e.salary = e.salary + :raise where e.id = :id")
    void addRaise(@Param("id") Long id, @Param("raise") Integer raise);


    // ===== FIX: IDEMPOTENCY KEY =====

    //returns 1 if the key is new, 0 if the key is already there
    @Modifying
    @Query(value = "insert into processed_request (request_key) values (:requestKey) on conflict do nothing", nativeQuery = true)
    int saveRequestKey(@Param("requestKey") String requestKey);
}