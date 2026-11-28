package com.service.fraud.entity;

import com.service.fraud.enums.FraudCheckResult;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "fraud_check",
        uniqueConstraints = @UniqueConstraint(name = "uq_fraud_check_transfer", columnNames = "transfer_id"))
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FraudCheckEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_fraud_check")
    private Long id;

    @Column(name = "transfer_id", nullable = false)
    private UUID transferId;

    @Column(name = "source_account", nullable = false, length = 50)
    private String sourceAccount;

    @Column(name = "target_account", nullable = false, length = 50)
    private String targetAccount;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "result", nullable = false, length = 20)
    private FraudCheckResult result;

    @Column(name = "rule_code", length = 50)
    private String ruleCode;   // rule to reject; null if permitted

    @Column(name = "reason")
    private String reason;     // reason for rejection; null if approved

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}