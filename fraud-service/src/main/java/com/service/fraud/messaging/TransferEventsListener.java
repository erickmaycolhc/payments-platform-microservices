package com.service.fraud.messaging;

import com.service.fraud.dto.event.EventEnvelope;
import com.service.fraud.dto.event.TransferInitiatedPayload;
import com.service.fraud.service.FraudCheckService;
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
public class TransferEventsListener {

    private static final String TRANSFER_INITIATED = "TransferInitiated";

    private final JsonMapper jsonMapper;
    private final FraudCheckService fraudCheckService;

    @KafkaListener(topics = "transfer.events")
    public void onTransferEvent(ConsumerRecord<String, String> record) {

        EventEnvelope envelope = jsonMapper.readValue(record.value(), EventEnvelope.class);

        try (MDC.MDCCloseable ignored = MDC.putCloseable("transferId", envelope.correlationId())) {

            if (!TRANSFER_INITIATED.equals(envelope.eventType())) {
                log.debug("Ignoring event {} ({})", envelope.eventId(), envelope.eventType());
                return;
            }

            TransferInitiatedPayload payload =
                    jsonMapper.treeToValue(envelope.payload(), TransferInitiatedPayload.class);

            fraudCheckService.process(envelope.eventId(), payload);
        }
    }
}