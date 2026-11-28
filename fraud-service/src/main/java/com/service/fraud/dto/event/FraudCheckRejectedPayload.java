package com.service.fraud.dto.event;

import java.util.UUID;

public record FraudCheckRejectedPayload(
        UUID transferId,
        String ruleCode,
        String reason
) {
}
