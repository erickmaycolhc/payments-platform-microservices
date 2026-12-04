package com.service.transaction.dto.event;

import java.util.UUID;

public record FraudCheckRejectedPayload(
        UUID transferId,
        String ruleCode,
        String reason
) {
}
