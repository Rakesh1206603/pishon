package in.pishon.shop.payment;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class CashfreeClientConfig {

    @Bean
    public RestClient cashfreeClient(CashfreeProperties props) {
        return RestClient.builder()
                .baseUrl(props.getBaseUrl())
                .defaultHeader("x-client-id", props.getClientId())
                .defaultHeader("x-client-secret", props.getClientSecret())
                .defaultHeader("x-api-version", props.getApiVersion())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}
