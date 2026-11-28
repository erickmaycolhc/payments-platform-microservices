package com.service.fraud.repository;

import com.service.fraud.entity.FraudRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FraudRuleRepository extends JpaRepository<FraudRuleEntity, Long> {

    Optional<FraudRuleEntity> findByCodeAndEnabledTrue(String code);
}
