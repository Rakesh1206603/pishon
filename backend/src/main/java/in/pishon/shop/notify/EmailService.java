package in.pishon.shop.notify;

import in.pishon.shop.domain.BusinessSettings;
import in.pishon.shop.repo.BusinessSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Transactional email through Brevo's REST API (free to 300/day).
 *
 * <p>Deliberately fail-soft: if no API key is configured, or the send fails,
 * the order is unaffected. The notification is already in the database and
 * visible in the dashboard, so email is an extra channel and never the
 * system of record.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String ENDPOINT = "https://api.brevo.com/v3/smtp/email";

    private final RestClient http;
    private final BusinessSettingsRepository settingsRepo;
    private final String apiKey;
    private final String fromEmail;
    private final String fromName;

    public EmailService(BusinessSettingsRepository settingsRepo,
                        @Value("${notify.brevo.api-key:}") String apiKey,
                        @Value("${notify.brevo.from-email:}") String fromEmail,
                        @Value("${notify.brevo.from-name:Pishon}") String fromName) {
        this.settingsRepo = settingsRepo;
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        this.fromName = fromName;
        this.http = RestClient.builder().baseUrl(ENDPOINT).build();

        if (!isConfigured()) {
            log.info("Email sending is off. Set BREVO_API_KEY and BREVO_FROM_EMAIL to enable it.");
        }
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank()
                && fromEmail != null && !fromEmail.isBlank();
    }

    /** Sent off the request thread so a slow mail API never delays checkout. */
    @Async
    public void send(String toEmail, String toName, String subject, String html) {
        if (!isConfigured()) {
            return;
        }
        if (toEmail == null || toEmail.isBlank()) {
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sender", Map.of("name", fromName, "email", fromEmail));
        body.put("to", List.of(Map.of("email", toEmail, "name", toName == null ? toEmail : toName)));
        body.put("subject", subject);
        body.put("htmlContent", html);

        try {
            http.post()
                    .header("api-key", apiKey)
                    .header("content-type", "application/json")
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Email sent to {}: {}", mask(toEmail), subject);
        } catch (Exception e) {
            // Never rethrow: a failed email must not fail an order.
            log.warn("Email to {} failed ({}). The dashboard notification still stands.",
                    mask(toEmail), e.getMessage());
        }
    }

    /** Alerts the owner. Honours the notifyEmail toggle in business settings. */
    public void toOwner(String subject, String html) {
        BusinessSettings s = settingsRepo.findById(1L).orElse(null);
        if (s == null || !s.isNotifyEmail()) {
            return;
        }
        String owner = s.getBusinessEmail();
        if (owner == null || owner.isBlank() || BusinessSettings.PLACEHOLDER.equals(owner)) {
            log.debug("Owner email alerts are on but no business email is set");
            return;
        }
        send(owner, s.getBrandName(), subject, html);
    }

    /** Keeps full addresses out of the log file. */
    private static String mask(String email) {
        int at = email.indexOf('@');
        return at <= 1 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
}
