package com.service.transaction.service;

import io.micrometer.core.instrument.MeterRegistry;

public interface OutboxMetricsService {

    void bindTo(MeterRegistry registry);
}
