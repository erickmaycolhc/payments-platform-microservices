package com.service.transaction.external;

import com.service.transaction.exception.custom.ResourceNotFoundException;
import com.service.transaction.exception.custom.ServiceUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@Slf4j
public class AccountClient {

    private final RestClient restClient;

    public AccountClient(@LoadBalanced RestClient.Builder builder) {
        this.restClient = builder.baseUrl("http://ACCOUNT-SERVICE").build();
    }

    public void verifyOwnership(String accountNumber) {
        try {
            restClient.get()
                    .uri("/api/v1/accounts/{accountNumber}", accountNumber)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Source account not found: " + accountNumber);
        } catch (RestClientException | IllegalStateException e) {
            log.error("Could not verify account {}: {}", accountNumber, e.getMessage());
            throw new ServiceUnavailableException("Could not verify the source account, please try again later");
        }
    }
}
