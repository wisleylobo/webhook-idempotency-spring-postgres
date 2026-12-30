package dev.wisley.webhook;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookProcessor {
    private final JdbcTemplate jdbc;

    public WebhookProcessor(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public boolean processOnce(String eventId, String payloadHash, long amountCents) {
        int inserted = jdbc.update(
            """
            INSERT INTO webhook_events (event_id, payload_hash, status)
            VALUES (?, ?, 'RECEIVED')
            ON CONFLICT (event_id) DO NOTHING
            """,
            eventId,
            payloadHash
        );

        if (inserted == 0) {
            return false;
        }

        jdbc.update(
            "INSERT INTO ledger_entries (event_id, amount_cents) VALUES (?, ?)",
            eventId,
            amountCents
        );

        jdbc.update(
            "UPDATE webhook_events SET status = 'PROCESSED', processed_at = NOW() WHERE event_id = ?",
            eventId
        );
        return true;
    }
}
