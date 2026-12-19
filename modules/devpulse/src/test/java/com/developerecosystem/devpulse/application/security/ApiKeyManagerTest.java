package com.developerecosystem.devpulse.application.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ApiKeyManagerTest {

    private final ApiKeyManager apiKeyManager = new ApiKeyManager();

    @Test
    void generatesUrlSafeUniqueKeys() {
        Set<String> keys = new HashSet<>();

        for (int i = 0; i < 100; i++) {
            String key = apiKeyManager.generate();
            assertThat(key).matches("[A-Za-z0-9_-]{43}");
            keys.add(key);
        }

        assertThat(keys).hasSize(100);
    }

    @Test
    void hashesApiKeyWithSha256() {
        assertThat(apiKeyManager.hash("test"))
                .isEqualTo("9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08");
    }

    @Test
    void hashIsDeterministicAndDiffersForDifferentKeys() {
        String first = apiKeyManager.hash("first-key");
        String second = apiKeyManager.hash("first-key");
        String other = apiKeyManager.hash("other-key");

        assertThat(first).hasSize(64).isEqualTo(second);
        assertThat(other).isNotEqualTo(first);
    }

    @Test
    void comparesApiKeyAgainstStoredHashInConstantTime() {
        String key = "plain-api-key";
        String storedHash = apiKeyManager.hash(key);

        assertThat(apiKeyManager.matches(key, storedHash)).isTrue();
        assertThat(apiKeyManager.matches("another-key", storedHash)).isFalse();
        assertThat(apiKeyManager.matches(null, storedHash)).isFalse();
        assertThat(apiKeyManager.matches(key, null)).isFalse();
    }
}
