package com.service.account.dto.event;

import java.math.BigDecimal;
import java.util.UUID;

public record FraudCheckApprovedPayload(
        UUID transferId,
        String sourceAccount,
        String targetAccount,
        BigDecimal amount,
        String currency
) {
}
