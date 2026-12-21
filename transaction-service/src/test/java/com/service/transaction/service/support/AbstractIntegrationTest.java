package com.service.transaction.service.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Duration;
import java.util.UUID;

import static org.awaitility.Awaitility.await;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
public class AbstractIntegrationTest {

    protected static final FakeAccountService accountService = new FakeAccountService();

    @DynamicPropertySource
    static void registerFakeAccountService(DynamicPropertyRegistry registry) {
        String uri = "http://localhost:" + accountService.port();
        // Registered under both spellings so the lookup does not depend on case handling
        registry.add("spring.cloud.discovery.client.simple.instances.ACCOUNT-SERVICE[0].uri", () -> uri);
        registry.add("spring.cloud.discovery.client.simple.instances.account-service[0].uri", () -> uri);
    }

    @Autowired
    protected KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private KafkaListenerEndpointRegistry listenerRegistry;

    @BeforeEach
    void waitForListenerAssignment() {
        await().atMost(Duration.ofSeconds(30)).until(() ->
                !listenerRegistry.getListenerContainers().isEmpty()
                        && listenerRegistry.getListenerContainers().stream()
                        .allMatch(container -> !container.getAssignedPartitions().isEmpty()));
    }

    protected void send(String topic, String json) {
        kafkaTemplate.send(topic, UUID.randomUUID().toString(), json);
    }
}
