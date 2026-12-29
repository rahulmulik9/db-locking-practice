package com.rahul.db_practice_locking.repository;

import com.rahul.db_practice_locking.entity.Employee;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;
import java.util.Optional;

public interface LockWaitRepository extends JpaRepository<Employee, Long> {

    // ===== PROBLEM: LOCK WAIT =====

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :id")
    Optional<Employee> findByIdWithLock(@Param("id") Long id);

    // ===== FIX: LOCK TIMEOUT =====

    @Modifying
    @Query(value = "set local lock_timeout = '2s'", nativeQuery = true)
    void setLockTimeout();
}