package com.service.fraud.service;

import com.service.fraud.dto.event.TransferInitiatedPayload;

public interface FraudCheckService {

    void process(String eventId, TransferInitiatedPayload payload);
}
