package com.developerecosystem.devpulse.domain.error;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorFingerprintTest {

    @Test
    void producesDeterministicSha256Fingerprint() {
        String first = ErrorFingerprint.compute(
                ErrorLevel.ERROR,
                "  Database   unavailable  ",
                "java.sql.SQLException: down\n\tat A.b(A.java:1)"
        );
        String second = ErrorFingerprint.compute(
                ErrorLevel.ERROR,
                "Database unavailable",
                "java.sql.SQLException: down\n\tat C.d(C.java:9)"
        );

        assertThat(first).hasSize(64).matches("[0-9a-f]{64}");
        assertThat(first).isEqualTo(second);
    }

    @Test
    void changesWhenLevelMessageOrTopStackTraceLineChanges() {
        String base = ErrorFingerprint.compute(ErrorLevel.ERROR, "Failure", "Top line\nat A");
        String otherLevel = ErrorFingerprint.compute(ErrorLevel.WARN, "Failure", "Top line\nat A");
        String otherMessage = ErrorFingerprint.compute(ErrorLevel.ERROR, "Other failure", "Top line\nat A");
        String otherTopLine = ErrorFingerprint.compute(
                ErrorLevel.ERROR,
                "Failure",
                "Other top line\nat A"
        );

        assertThat(otherLevel).isNotEqualTo(base);
        assertThat(otherMessage).isNotEqualTo(base);
        assertThat(otherTopLine).isNotEqualTo(base);
    }

    @Test
    void handlesMissingStackTraceAndBlankLines() {
        String noStack = ErrorFingerprint.compute(ErrorLevel.INFO, "Hello", null);
        String blankStack = ErrorFingerprint.compute(ErrorLevel.INFO, "Hello", "  \n\n");

        assertThat(noStack).hasSize(64);
        assertThat(noStack).isEqualTo(blankStack);
    }
}
