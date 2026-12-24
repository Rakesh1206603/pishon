package in.pishon.shop.web;

import in.pishon.shop.payment.CashfreeSignatureVerifier;
import in.pishon.shop.payment.PaymentEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments/cashfree")
public class CashfreeWebhookController {

    private static final Logger log = LoggerFactory.getLogger(CashfreeWebhookController.class);

    private final CashfreeSignatureVerifier verifier;
    private final PaymentEventService events;

    public CashfreeWebhookController(CashfreeSignatureVerifier verifier, PaymentEventService events) {
        this.verifier = verifier;
        this.events = events;
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            // Bound as String on purpose. A DTO would be reserialised and the
            // signature check would then fail every time.
            @RequestBody String rawBody,
            @RequestHeader(value = "x-webhook-signature", required = false) String signature,
            @RequestHeader(value = "x-webhook-timestamp", required = false) String timestamp) {

        if (!verifier.isValid(rawBody, signature, timestamp)) {
            log.warn("Rejected webhook with an invalid signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            events.applyVerified(rawBody);
        } catch (Exception e) {
            log.error("Failed to apply a verified webhook", e);
            // 500 asks Cashfree to retry, which is what we want on a transient fault.
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        return ResponseEntity.ok().build();
    }
}
