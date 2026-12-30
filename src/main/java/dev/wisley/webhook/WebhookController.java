package dev.wisley.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WebhookController {
    private final WebhookProcessor processor;
    private final ObjectMapper mapper;
    private final String secret;

    public WebhookController(
        WebhookProcessor processor,
        ObjectMapper mapper,
        @Value("${webhook.secret}") String secret
    ) {
        this.processor = processor;
        this.mapper = mapper;
        this.secret = secret;
    }

    @PostMapping("/webhooks/payments")
    public ResponseEntity<Map<String, Object>> receive(
        @RequestHeader(value = "X-Signature", required = false) String signature,
        @RequestBody byte[] rawBody
    ) throws Exception {
        if (!HmacSignatureVerifier.isValid(rawBody, signature, secret)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "invalid_signature"));
        }

        JsonNode json = mapper.readTree(rawBody);
        String eventId = json.path("event_id").asText("");
        long amountCents = json.path("amount_cents").asLong(-1);
        if (eventId.isBlank() || amountCents <= 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid_payload"));
        }

        String hash = HmacSignatureVerifier.sha256Hex(rawBody);
        boolean processed = processor.processOnce(eventId, hash, amountCents);
        return ResponseEntity.ok(Map.of(
            "event_id", eventId,
            "status", processed ? "processed" : "duplicate_ignored"
        ));
    }
}
