package com.service.fraud.dto.event;

import com.service.fraud.enums.FraudCheckResult;

public record FraudDecision(
        FraudCheckResult result,
        String ruleCode,
        String reason
)
{
    public static FraudDecision approved() {
        return new FraudDecision(FraudCheckResult.APPROVED, null, null);
    }

    public static FraudDecision rejected(String ruleCode, String reason) {
        return new FraudDecision(FraudCheckResult.REJECTED, ruleCode, reason);
    }
}
