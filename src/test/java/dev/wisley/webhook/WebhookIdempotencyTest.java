package dev.wisley.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class WebhookIdempotencyTest {

    @Autowired
    private WebhookProcessor processor;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void concurrentRetriesCreateSingleLedgerEntry() throws Exception {
        String eventId = "evt_" + UUID.randomUUID();
        byte[] body = ("{\"event_id\":\"" + eventId + "\",\"amount_cents\":14900}")
            .getBytes(StandardCharsets.UTF_8);
        String hash = HmacSignatureVerifier.sha256Hex(body);

        int threads = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        try (var pool = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < threads; i++) {
                Callable<Boolean> task = () -> {
                    start.await();
                    return processor.processOnce(eventId, hash, 14900L);
                };
                results.add(pool.submit(task));
            }
            start.countDown();
            long winners = 0;
            for (Future<Boolean> f : results) {
                if (Boolean.TRUE.equals(f.get())) {
                    winners++;
                }
            }
            assertThat(winners).isEqualTo(1);
        }

        Integer ledgerCount = jdbc.queryForObject(
            "SELECT COUNT(*) FROM ledger_entries WHERE event_id = ?",
            Integer.class,
            eventId
        );
        assertThat(ledgerCount).isEqualTo(1);
    }
}
