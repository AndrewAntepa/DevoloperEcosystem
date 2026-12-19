package com.developerecosystem.devpulse.domain.error;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class ErrorFingerprint {

    private ErrorFingerprint() {
    }

    public static String compute(ErrorLevel level, String message, String stackTrace) {
        String payload = level.name()
                + "\n"
                + normalizeMessage(message)
                + "\n"
                + firstSignificantStackTraceLine(stackTrace);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private static String normalizeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message.trim().replaceAll("\\s+", " ");
    }

    private static String firstSignificantStackTraceLine(String stackTrace) {
        if (stackTrace == null || stackTrace.isBlank()) {
            return "";
        }
        for (String line : stackTrace.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                return trimmed;
            }
        }
        return "";
    }
}
