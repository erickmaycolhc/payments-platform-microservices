package com.service.account.messaging;

import com.service.account.dto.event.EventEnvelope;
import com.service.account.dto.event.FraudCheckApprovedPayload;
import com.service.account.service.FundsMovementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class FraudEventsListener {

    private static final String FRAUD_CHECK_APPROVED = "FraudCheckApproved";

    private final JsonMapper jsonMapper;
    private final FundsMovementService fundsMovementService;

    @KafkaListener(topics = "fraud.events", properties = "auto.offset.reset=latest")
    public void onFraudEvent(ConsumerRecord<String, String> record) {

        EventEnvelope envelope = jsonMapper.readValue(record.value(), EventEnvelope.class);

        try (MDC.MDCCloseable ignored = MDC.putCloseable("transferId", envelope.correlationId())){

            if (!FRAUD_CHECK_APPROVED.equals(envelope.eventType())) {
                log.debug("Ignoring event {} ({})", envelope.eventId(), envelope.eventType());
                return;
            }

            FraudCheckApprovedPayload payload = jsonMapper.treeToValue(envelope.payload(), FraudCheckApprovedPayload.class);

            log.info("Received FraudCheckApproved eventId={} transferId={}", envelope.eventId(), payload.transferId());
            fundsMovementService.process(envelope.eventId(), payload);
        }
    }
}
