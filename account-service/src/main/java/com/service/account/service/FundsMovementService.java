package com.service.account.service;

import com.service.account.dto.event.FraudCheckApprovedPayload;

public interface FundsMovementService {

    void process(String eventId, FraudCheckApprovedPayload payload);
}
