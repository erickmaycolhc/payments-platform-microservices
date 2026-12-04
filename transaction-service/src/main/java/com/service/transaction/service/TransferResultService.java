package com.service.transaction.service;

import com.service.transaction.dto.event.FraudCheckApprovedPayload;
import com.service.transaction.dto.event.FraudCheckRejectedPayload;
import com.service.transaction.dto.event.FundsFailedPayload;
import com.service.transaction.dto.event.FundsMovedPayload;

public interface TransferResultService {

    void handleFundsMoved(String eventId, FundsMovedPayload payload);

    void handleFundsFailed(String eventId, FundsFailedPayload payload);

    void handleFraudApproved(String eventId, FraudCheckApprovedPayload payload);

    void handleFraudRejected(String eventId, FraudCheckRejectedPayload payload);
}
