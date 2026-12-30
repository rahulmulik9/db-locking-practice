package com.rahul.db_practice_locking.dto;

public record LockWaitResponse(Integer before, Integer expected, Integer actual, Long managerWaitMillis) {
}