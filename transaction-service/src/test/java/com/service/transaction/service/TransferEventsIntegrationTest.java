package com.service.transaction.service;

import com.service.transaction.dto.transfer.TransferRequest;
import com.service.transaction.entity.OutboxEventEntity;
import com.service.transaction.entity.TransferStatusHistoryEntity;
import com.service.transaction.enums.TransferStatus;
import com.service.transaction.repository.OutboxEventRepository;
import com.service.transaction.repository.TransferRepository;
import com.service.transaction.repository.TransferStatusHistoryRepository;
import com.service.transaction.service.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import java.math.BigDecimal;


public class TransferEventsIntegrationTest extends AbstractIntegrationTest {

    @Autowired private TransferService transferService;
    @Autowired private TransferRepository transferRepository;
    @Autowired private TransferStatusHistoryRepository historyRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;

    @Test
    void fraudApprovedThenFundsMoved_completesTransfer() {
        // given
        UUID transferId = newTransfer();

        // when / then
        send("fraud.events", fraudApproved(newEventId("fraud-service"), transferId));
        awaitStatus(transferId, TransferStatus.APPROVED);

        send("account.events", fundsMoved(newEventId("account-service"), transferId));
        awaitStatus(transferId, TransferStatus.COMPLETED);

        assertThat(historyOf(transferId))
                .containsExactly(TransferStatus.PENDING, TransferStatus.APPROVED, TransferStatus.COMPLETED);
        assertThat(outboxEventTypes(transferId))
                .containsExactlyInAnyOrder("TransferInitiated", "TransferCompleted");
    }

    @Test
    void fraudRejected_marksTransferRejectedAndPublishesTransferFailed() {
        // given
        UUID transferId = newTransfer();

        // when
        send("fraud.events", fraudRejected(newEventId("fraud-service"), transferId, "Amount exceeds the maximum"));

        // then
        awaitStatus(transferId, TransferStatus.REJECTED);
        assertThat(transferRepository.findById(transferId).orElseThrow().getFailureReason())
                .isEqualTo("Amount exceeds the maximum");
        assertThat(historyOf(transferId)).containsExactly(TransferStatus.PENDING, TransferStatus.REJECTED);
        assertThat(outboxEventTypes(transferId)).contains("TransferFailed");
    }

    @Test
    void fraudApprovedThenFundsFailed_marksTransferFailed() {
        // given
        UUID transferId = newTransfer();

        // when
        send("fraud.events", fraudApproved(newEventId("fraud-service"), transferId));
        awaitStatus(transferId, TransferStatus.APPROVED);
        send("account.events", fundsFailed(newEventId("account-service"), transferId, "Insufficient funds"));

        // then
        awaitStatus(transferId, TransferStatus.FAILED);
        assertThat(transferRepository.findById(transferId).orElseThrow().getFailureReason())
                .isEqualTo("Insufficient funds");
        assertThat(historyOf(transferId))
                .containsExactly(TransferStatus.PENDING, TransferStatus.APPROVED, TransferStatus.FAILED);
        assertThat(outboxEventTypes(transferId)).contains("TransferFailed");
    }

    @Test
    void sameFraudEventTwice_changesStatusOnlyOnce() {
        // given
        UUID transferId = newTransfer();
        UUID markerTransferId = newTransfer();
        String eventId = newEventId("fraud-service");

        // when: the same event arrives twice, followed by a marker event
        send("fraud.events", fraudApproved(eventId, transferId));
        send("fraud.events", fraudApproved(eventId, transferId));
        send("fraud.events", fraudApproved(newEventId("fraud-service"), markerTransferId));

        // then: once the marker is processed, the duplicate has been processed too
        awaitStatus(markerTransferId, TransferStatus.APPROVED);
        assertThat(historyOf(transferId)).containsExactly(TransferStatus.PENDING, TransferStatus.APPROVED);
    }

    // ---- helpers ----

    private UUID newTransfer() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        TransferRequest request = new TransferRequest(
                "SRC-" + suffix, "TGT-" + suffix, new BigDecimal("50.00"), "PEN", "test");
        return transferService.createTransfer(UUID.randomUUID().toString(), request).id();
    }

    private String newEventId(String source) {
        return source + "-" + UUID.randomUUID();
    }

    private void awaitStatus(UUID transferId, TransferStatus expected) {
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(transferRepository.findById(transferId).orElseThrow().getStatus()).isEqualTo(expected));
    }

    private List<TransferStatus> historyOf(UUID transferId) {
        return historyRepository.findByTransferIdOrderByChangeAtAsc(transferId).stream()
                .map(TransferStatusHistoryEntity::getStatus)
                .toList();
    }

    private List<String> outboxEventTypes(UUID transferId) {
        return outboxEventRepository.findAll().stream()
                .filter(e -> transferId.equals(e.getAggregateId()))
                .map(OutboxEventEntity::getEventType)
                .toList();
    }

    private String fraudApproved(String eventId, UUID transferId) {
        return envelope(eventId, "FraudCheckApproved", transferId, """
                {"transferId":"%s","sourceAccount":"SRC","targetAccount":"TGT","amount":50.00,"currency":"PEN"}
                """.formatted(transferId));
    }

    private String fraudRejected(String eventId, UUID transferId, String reason) {
        return envelope(eventId, "FraudCheckRejected", transferId, """
                {"transferId":"%s","ruleCode":"MAX_AMOUNT_PEN","reason":"%s"}
                """.formatted(transferId, reason));
    }

    private String fundsMoved(String eventId, UUID transferId) {
        return envelope(eventId, "FundsMoved", transferId, """
                {"transferId":"%s","sourceAccount":"SRC","targetAccount":"TGT","amount":50.00,"currency":"PEN"}
                """.formatted(transferId));
    }

    private String fundsFailed(String eventId, UUID transferId, String reason) {
        return envelope(eventId, "FundsFailed", transferId, """
                {"transferId":"%s","reason":"%s"}
                """.formatted(transferId, reason));
    }

    private String envelope(String eventId, String eventType, UUID transferId, String payload) {
        return """
                {"eventId":"%s","eventType":"%s","occurredAt":"2026-01-01T10:00:00",
                 "correlationId":"%s","payload":%s}
                """.formatted(eventId, eventType, transferId, payload);
    }
}
