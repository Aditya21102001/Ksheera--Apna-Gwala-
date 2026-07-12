package com.ksheera.ai;

import com.ksheera.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/** Thin client for the Python LangChain AI microservice. */
@Component
public class AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final RestClient client;

    public AiClient(RestClient.Builder builder, AppProperties props) {
        this.client = builder.baseUrl(props.ai().baseUrl()).build();
    }

    public record PromoCopyRequest(String occasion, List<String> products, String tone) {}
    public record PromoCopy(String title, String body) {}

    public PromoCopy generatePromoCopy(PromoCopyRequest request) {
        try {
            return client.post()
                    .uri("/ai/promo-copy")
                    .body(request)
                    .retrieve()
                    .body(PromoCopy.class);
        } catch (Exception e) {
            log.warn("AI promo-copy generation failed, using fallback: {}", e.getMessage());
            String products = request.products() == null ? "our fresh dairy" : String.join(", ", request.products());
            return new PromoCopy(
                    "Fresh from the farm!",
                    "Enjoy " + products + " today. Order now for farm-fresh goodness delivered to your door.");
        }
    }
}
