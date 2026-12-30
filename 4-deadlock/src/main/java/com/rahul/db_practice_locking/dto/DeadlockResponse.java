package com.rahul.db_practice_locking.dto;

public record DeadlockResponse(Integer before, Integer expected, Integer priyaActual, Integer amitActual) {
}