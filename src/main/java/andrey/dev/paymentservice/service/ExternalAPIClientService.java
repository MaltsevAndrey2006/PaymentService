package andrey.dev.paymentservice.service;

import andrey.dev.paymentservice.client.ExternalAPIClient;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalAPIClientService {

    private final ExternalAPIClient externalAPIClient;

    @CircuitBreaker(name = "externalAPI-service")
    public Integer getRandom() {
        log.info("Calling externalAPI-service");
        return externalAPIClient.getExternalAIP();
    }
}
