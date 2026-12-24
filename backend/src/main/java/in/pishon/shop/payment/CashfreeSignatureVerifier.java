package in.pishon.shop.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

/**
 * Cashfree signs webhooks as Base64(HMAC-SHA256(timestamp + rawBody, clientSecret)).
 * The raw body matters: reserialising the JSON changes the bytes and the
 * signature will never match again.
 */
@Component
public class CashfreeSignatureVerifier {

    private static final Logger log = LoggerFactory.getLogger(CashfreeSignatureVerifier.class);
    private static final long MAX_SKEW_SECONDS = 300;

    private final CashfreeProperties props;

    public CashfreeSignatureVerifier(CashfreeProperties props) {
        this.props = props;
    }

    public boolean isValid(String rawBody, String signature, String timestamp) {
        if (signature == null || timestamp == null) {
            return false;
        }
        try {
            long ts = Long.parseLong(timestamp.trim());
            if (Math.abs(Instant.now().getEpochSecond() - ts) > MAX_SKEW_SECONDS) {
                log.warn("Rejecting webhook: timestamp outside the {}s replay window", MAX_SKEW_SECONDS);
                return false;
            }

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(props.getClientSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((timestamp + rawBody).getBytes(StandardCharsets.UTF_8));
            String expected = Base64.getEncoder().encodeToString(digest);

            // Constant-time: String.equals leaks how much of the signature matched.
            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8));

        } catch (Exception e) {
            log.warn("Webhook signature verification failed: {}", e.getMessage());
            return false;
        }
    }
}
