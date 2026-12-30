package com.service.transaction.service;

import com.service.transaction.entity.OutboxEventEntity;
import com.service.transaction.entity.TransferEntity;
import com.service.transaction.repository.OutboxEventRepository;
import com.service.transaction.repository.TransferRepository;
import com.service.transaction.service.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class TransferHttpIntegrationTest extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TransferRepository transferRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;

    /*
    @Test
    void createTransfer_ownedSourceAccount_savesPendingTransferAndPublishesTransferInitiated() throws Exception {
        // given
        String source = newAccountNumber();
        accountService.respond(source, 200);
        String idempotencyKey = UUID.randomUUID().toString();

        // when
        mockMvc.perform(post("/api/v1/transfers")
                        .with(jwt().jwt(j -> j.subject("user-1")))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(source)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // then: token was relayed to account-service
        assertThat(accountService.authorizationHeaders()).contains("Bearer token");

        // then: transfer saved and TransferInitiated published by the scheduler
        TransferEntity transfer = transferRepository.findByIdempotencyKey(idempotencyKey).orElseThrow();
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            OutboxEventEntity event = outboxEventRepository.findAll().stream()
                    .filter(e -> transfer.getId().equals(e.getAggregateId()))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("No outbox event yet"));
            assertThat(event.getEventType()).isEqualTo("TransferInitiated");
            assertThat(event.getPublishedAt()).isNotNull();
        });
    }


    @Test
    void createTransfer_sourceAccountNotOwned_returns404AndSavesNothing() throws Exception {
        // given: the fake answers 404 for unknown accounts
        String source = newAccountNumber();
        String idempotencyKey = UUID.randomUUID().toString();

        // when / then
        mockMvc.perform(post("/api/v1/transfers")
                        .with(jwt().jwt(j -> j.subject("user-1")))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(source)))
                .andExpect(status().isNotFound());

        assertThat(transferRepository.findByIdempotencyKey(idempotencyKey)).isEmpty();
    }
     */

    @Test
    void createTransfer_accountServiceFails_returns503AndSavesNothing() throws Exception {
        // given
        String source = newAccountNumber();
        accountService.respond(source, 500);
        String idempotencyKey = UUID.randomUUID().toString();

        // when / then
        mockMvc.perform(post("/api/v1/transfers")
                        .with(jwt().jwt(j -> j.subject("user-1")))
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(source)))
                .andExpect(status().isServiceUnavailable());

        assertThat(transferRepository.findByIdempotencyKey(idempotencyKey)).isEmpty();
    }

    @Test
    void createTransfer_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/transfers")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(transferJson(newAccountNumber())))
                .andExpect(status().isUnauthorized());
    }

    private String newAccountNumber() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private String transferJson(String source) {
        return """
                {"sourceAccount":"%s","targetAccount":"TARGET-ACCOUNT","amount":50.00,
                 "currency":"PEN","description":"test"}
                """.formatted(source);
    }
}
