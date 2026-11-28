package com.service.fraud.repository;

import com.service.fraud.entity.FraudCheckEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface FraudCheckRepository extends JpaRepository<FraudCheckEntity, Long> {

    long countBySourceAccountAndCreatedAtAfter(String sourceAccount, LocalDateTime since);
}
