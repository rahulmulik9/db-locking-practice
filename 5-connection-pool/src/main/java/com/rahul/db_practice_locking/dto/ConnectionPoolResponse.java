package com.rahul.db_practice_locking.dto;

public record ConnectionPoolResponse(Integer priyaActual, Integer amitActual, String viewResult, Long viewWaitMillis) {
}