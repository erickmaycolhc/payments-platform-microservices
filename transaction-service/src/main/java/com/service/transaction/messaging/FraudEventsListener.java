package com.service.transaction.messaging;

import com.service.transaction.dto.event.EventEnvelope;
import com.service.transaction.dto.event.FraudCheckApprovedPayload;
import com.service.transaction.dto.event.FraudCheckRejectedPayload;
import com.service.transaction.service.TransferResultService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class FraudEventsListener {

    private final TransferResultService transferResultService;
    private final JsonMapper jsonMapper;

    @KafkaListener(topics = "fraud.events")
    public void onFraudEvent(ConsumerRecord<String, String> record) {

        EventEnvelope envelope = jsonMapper.readValue(record.value(), EventEnvelope.class);

        try (MDC.MDCCloseable ignored = MDC.putCloseable("transferId", envelope.correlationId())) {

            switch (envelope.eventType()) {
                case "FraudCheckApproved" -> transferResultService.handleFraudApproved(
                        envelope.eventId(),
                        jsonMapper.treeToValue(envelope.payload(), FraudCheckApprovedPayload.class));
                case "FraudCheckRejected" -> transferResultService.handleFraudRejected(
                        envelope.eventId(),
                        jsonMapper.treeToValue(envelope.payload(), FraudCheckRejectedPayload.class));
                default -> log.debug("Ignoring event {} ({})", envelope.eventId(), envelope.eventType());
            }
        }
    }
}
