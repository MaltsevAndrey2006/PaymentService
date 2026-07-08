package andrey.dev.paymentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(
        name = "externalAPI-service",
        url = "${external.service.url}"
)
public interface ExternalAPIClient {

    @GetMapping("/api/v1/externalAIP")
    Integer getExternalAIP();

}
