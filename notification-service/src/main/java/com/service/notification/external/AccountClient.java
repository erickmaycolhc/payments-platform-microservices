package com.service.notification.external;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class AccountClient {

    private final WebClient webClient;

    public AccountClient(@LoadBalanced WebClient.Builder builder) {
        this.webClient = builder.baseUrl("http://ACCOUNT-SERVICE").build();
    }

    public Mono<Void> verifyOwnership(String accountNumber) {
        return webClient.get()
                .uri("/api/v1/accounts/{accountNumber}", accountNumber)
                .retrieve()
                .toBodilessEntity()
                .then()
                .onErrorMap(WebClientResponseException.NotFound.class,
                        e -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Account not found: " + accountNumber))
                .onErrorMap(e -> !(e instanceof ResponseStatusException), e -> {
                    log.error("Could not verify account {}: {}", accountNumber, e.getMessage());
                    return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "Could not verify the account, please try again later");
                });
    }
}
