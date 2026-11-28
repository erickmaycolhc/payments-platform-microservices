package com.service.fraud.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic fraudEventsTopic() {
        return TopicBuilder.name("fraud.events")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
