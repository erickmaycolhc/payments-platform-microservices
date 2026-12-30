package com.service.fraud.service.impl;

import com.service.fraud.dto.event.FraudCheckApprovedPayload;
import com.service.fraud.dto.event.FraudCheckRejectedPayload;
import com.service.fraud.dto.event.FraudDecision;
import com.service.fraud.dto.event.TransferInitiatedPayload;
import com.service.fraud.entity.FraudCheckEntity;
import com.service.fraud.entity.ProcessedMessageEntity;
import com.service.fraud.enums.FraudCheckResult;
import com.service.fraud.messaging.OutboxEventRecorder;
import com.service.fraud.repository.FraudCheckRepository;
import com.service.fraud.repository.ProcessedMessageRepository;
import com.service.fraud.service.FraudCheckService;
import com.service.fraud.service.evaluator.FraudRuleEvaluator;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class FraudCheckServiceImpl implements FraudCheckService {

    private final FraudCheckRepository fraudCheckRepository;
    private final ProcessedMessageRepository processedMessageRepository;
    private final FraudRuleEvaluator fraudRuleEvaluator;
    private final OutboxEventRecorder outboxEventRecorder;
    private final MeterRegistry meterRegistry;

    @Override
    @Transactional
    public void process(String eventId, TransferInitiatedPayload payload) {
        if (processedMessageRepository.existsById(eventId)) {
            log.info("Event {} already processed, skipping", eventId);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        FraudDecision decision = fraudRuleEvaluator.evaluate(payload, now);

        fraudCheckRepository.save(FraudCheckEntity.builder()
                .transferId(payload.transferId())
                .sourceAccount(payload.sourceAccount())
                .targetAccount(payload.targetAccount())
                .amount(payload.amount())
                .currency(payload.currency())
                .result(decision.result())
                .ruleCode(decision.ruleCode())
                .reason(decision.reason())
                .createdAt(now)
                .build());

        meterRegistry.counter("fraud.cheks",
                "result", decision.result().name(),
                       "rule", decision.ruleCode() == null ? "none" : decision.ruleCode()).increment();

        if(decision.result() == FraudCheckResult.APPROVED) {
            outboxEventRecorder.record(
                    payload.transferId(),
                    "FraudCheckApproved",
                    new FraudCheckApprovedPayload(
                            payload.transferId(),
                            payload.sourceAccount(),
                            payload.targetAccount(),
                            payload.amount(),
                            payload.currency()
                    ),
                    now
            );
        } else {
            outboxEventRecorder.record(
                    payload.transferId(),
                    "FraudCheckRejected",
                    new FraudCheckRejectedPayload(
                            payload.transferId(),
                            decision.ruleCode(),
                            decision.reason()
                    ),
                    now
            );
        }

        processedMessageRepository.save(ProcessedMessageEntity.builder()
                .messageId(eventId)
                .processedAt(now)
                .build());

        log.info("Fraud check for transfer {}: {} {}", payload.transferId(), decision.result(),
                decision.ruleCode() != null ? "(" + decision.ruleCode() + ")" : "");
    }
}