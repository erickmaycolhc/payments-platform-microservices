package com.service.fraud.service.evaluator;

import com.service.fraud.dto.event.FraudDecision;
import com.service.fraud.dto.event.TransferInitiatedPayload;
import com.service.fraud.repository.FraudCheckRepository;
import com.service.fraud.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FraudRuleEvaluator {

    private static final String MAX_AMOUNT_PREFIX = "MAX_AMOUNT_";
    private static final String MAX_TX_PER_MINUTE = "MAX_TX_PER_MINUTE";

    private final FraudRuleRepository fraudRuleRepository;
    private final FraudCheckRepository fraudCheckRepository;

    public FraudDecision evaluate(TransferInitiatedPayload payload, LocalDateTime now) {
        return checkMaxAmount(payload)
                .or(() -> checkTransfersPerMinute(payload, now))
                .orElseGet(FraudDecision::approved);
    }

    private Optional<FraudDecision> checkMaxAmount(TransferInitiatedPayload payload) {
        String ruleCode = MAX_AMOUNT_PREFIX + payload.currency();

        return fraudRuleRepository.findByCodeAndEnabledTrue(ruleCode)
                .filter(rule -> payload.amount().compareTo(rule.getThreshold()) > 0)
                .map(rule -> FraudDecision.rejected(ruleCode,
                        "Amount exceeds the maximum allowed of %s %s"
                                .formatted(rule.getThreshold().stripTrailingZeros().toPlainString(),
                                        payload.currency())));
    }

    private Optional<FraudDecision> checkTransfersPerMinute(TransferInitiatedPayload payload, LocalDateTime now) {
        return fraudRuleRepository.findByCodeAndEnabledTrue(MAX_TX_PER_MINUTE)
                .filter(rule -> {
                    long recent = fraudCheckRepository.countBySourceAccountAndCreatedAtAfter(
                            payload.sourceAccount(), now.minusMinutes(1));
                    return BigDecimal.valueOf(recent).compareTo(rule.getThreshold()) >= 0;
                })
                .map(rule -> FraudDecision.rejected(MAX_TX_PER_MINUTE,
                        "Too many transfers from the same account in the last minute"));
    }
}
