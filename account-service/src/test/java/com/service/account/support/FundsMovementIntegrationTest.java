package com.service.account.support;

import com.service.account.entity.AccountEntity;
import com.service.account.entity.AccountMovementEntity;
import com.service.account.entity.CustomerEntity;
import com.service.account.entity.OutboxEventEntity;
import static org.assertj.core.api.Assertions.assertThat;
import com.service.account.enums.AccountStatus;
import com.service.account.enums.CustomerStatus;
import com.service.account.enums.MovementType;
import com.service.account.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
public class FundsMovementIntegrationTest {

    @Autowired private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired private KafkaListenerEndpointRegistry listenerRegistry;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private AccountRepository accountRepository;
    @Autowired private AccountMovementRepository movementRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @Autowired private ProcessedMessageRepository processedMessageRepository;

    @BeforeEach
    void waitForListenerAssignment() {
        await().atMost(Duration.ofSeconds(30)).until(() ->
                !listenerRegistry.getListenerContainers().isEmpty()
                        && listenerRegistry.getListenerContainers().stream()
                        .allMatch(container -> !container.getAssignedPartitions().isEmpty()));
    }

    @Test
    void fraudCheckApproved_validTransfer_movesFundsAndPublishesFundsMoved() {
        // given
        String source = newAccount("100.00");
        String target = newAccount("0.00");
        UUID transferId = UUID.randomUUID();

        // when
        send(approvedEvent("fraud-service-" + transferId, transferId, source, target, "30.00"));

        // then: balances
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            assertThat(balanceOf(source)).isEqualByComparingTo("70.00");
            assertThat(balanceOf(target)).isEqualByComparingTo("30.00");
        });

        // then: one DEBIT and one CREDIT for this transfer
        List<AccountMovementEntity> movements = movementRepository.findAll().stream()
                .filter(m -> transferId.equals(m.getTransferId()))
                .toList();
        assertThat(movements).extracting(AccountMovementEntity::getType)
                .containsExactlyInAnyOrder(MovementType.DEBIT, MovementType.CREDIT);

        // then: FundsMoved saved in the outbox and published by the scheduler
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            OutboxEventEntity event = outboxEventFor(transferId);
            assertThat(event.getEventType()).isEqualTo("FundsMoved");
            assertThat(event.getPublishedAt()).isNotNull();
        });
    }

    @Test
    void fraudCheckApproved_sameEventTwice_movesFundsOnlyOnce() {
        // given
        String source = newAccount("100.00");
        String target = newAccount("0.00");
        UUID transferId = UUID.randomUUID();
        String eventId = "fraud-service-" + transferId;

        // when: the same event arrives twice, followed by a marker event
        send(approvedEvent(eventId, transferId, source, target, "30.00"));
        send(approvedEvent(eventId, transferId, source, target, "30.00"));
        UUID markerId = UUID.randomUUID();
        send(approvedEvent("marker-" + markerId, markerId, newAccount("10.00"), newAccount("0.00"), "1.00"));

        // then: once the marker is processed, the duplicate has been processed too
        await().atMost(Duration.ofSeconds(20))
                .until(() -> processedMessageRepository.existsById("marker-" + markerId));
        assertThat(balanceOf(source)).isEqualByComparingTo("70.00");
        assertThat(balanceOf(target)).isEqualByComparingTo("30.00");
    }

    @Test
    void fraudCheckApproved_insufficientFunds_publishesFundsFailedAndKeepsBalances() {
        String source = newAccount("10.00");
        String target = newAccount("0.00");
        UUID transferId = UUID.randomUUID();

        send(approvedEvent("fraud-service-" + transferId, transferId, source, target, "50.00"));

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            OutboxEventEntity event = outboxEventFor(transferId);
            assertThat(event.getEventType()).isEqualTo("FundsFailed");
            assertThat(event.getPayload()).contains("Insufficient funds");
        });
        assertThat(balanceOf(source)).isEqualByComparingTo("10.00");
        assertThat(balanceOf(target)).isEqualByComparingTo("0.00");
    }

    // ---- helpers ----

    private String newAccount(String balance) {
        LocalDateTime now = LocalDateTime.now();
        CustomerEntity customer = customerRepository.save(CustomerEntity.builder()
                .documentType("DNI")
                .documentNumber(UUID.randomUUID().toString().substring(0, 12))
                .fullName("Test Customer")
                .email("test@example.com")
                .status(CustomerStatus.ACTIVE)
                .ownerId(UUID.randomUUID().toString())
                .createdAt(now)
                .build());

        String accountNumber = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        accountRepository.save(AccountEntity.builder()
                .customer(customer)
                .accountNumber(accountNumber)
                .currency("PEN")
                .balance(new BigDecimal(balance))
                .status(AccountStatus.ACTIVE)
                .createdAt(now)
                .build());
        return accountNumber;
    }

    private BigDecimal balanceOf(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber).orElseThrow().getBalance();
    }

    private OutboxEventEntity outboxEventFor(UUID transferId) {
        return outboxEventRepository.findAll().stream()
                .filter(e -> transferId.equals(e.getAggregateId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No outbox event yet for " + transferId));
    }

    private void send(String json) {
        kafkaTemplate.send("fraud.events", UUID.randomUUID().toString(), json);
    }

    private String approvedEvent(String eventId, UUID transferId, String source, String target, String amount) {
        return """
                {"eventId":"%s","eventType":"FraudCheckApproved","occurredAt":"2026-01-01T10:00:00",
                 "correlationId":"%s",
                 "payload":{"transferId":"%s","sourceAccount":"%s","targetAccount":"%s",
                            "amount":%s,"currency":"PEN"}}
                """.formatted(eventId, transferId, transferId, source, target, amount);
    }
}