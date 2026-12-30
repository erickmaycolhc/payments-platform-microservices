package com.service.fraud.service.impl;

import com.service.fraud.repository.OutboxEventRepository;
import com.service.fraud.service.OutboxMetricsService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxMetricsServiceImpl implements OutboxMetricsService {

    private final OutboxEventRepository outboxEventRepository;

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("outbox.events.pending", outboxEventRepository, OutboxEventRepository::countByPublishedAtIsNull)
                .description("Outbox events saved but not yet published to Kafka")
                .register(registry);
    }
}
