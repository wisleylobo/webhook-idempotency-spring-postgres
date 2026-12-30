package dev.wisley.webhook;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class HmacSignatureVerifier {
    private static final String HMAC_SHA256 = "HmacSHA256";

    private HmacSignatureVerifier() {}

    public static String signHex(byte[] rawBody, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return HexFormat.of().formatHex(mac.doFinal(rawBody));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute HMAC-SHA256", e);
        }
    }

    public static boolean isValid(byte[] rawBody, String providedHex, String secret) {
        if (providedHex == null || providedHex.isBlank()) {
            return false;
        }
        String expected = signHex(rawBody, secret);
        return MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.US_ASCII),
            providedHex.trim().toLowerCase().getBytes(StandardCharsets.US_ASCII)
        );
    }

    public static String sha256Hex(byte[] rawBody) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.doFinal(rawBody));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute SHA-256", e);
        }
    }
}
