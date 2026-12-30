package com.rahul.db_practice_locking.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class ProcessedRequest {

    @Id
    private String requestKey;   //primary key, so the same key can't be saved twice
}