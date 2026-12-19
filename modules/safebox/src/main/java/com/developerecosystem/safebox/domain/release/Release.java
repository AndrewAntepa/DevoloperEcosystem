package com.developerecosystem.safebox.domain.release;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Release(
        UUID id,
        UUID ownerId,
        UUID projectId,
        UUID deploymentId,
        String version,
        UUID backupId,
        String summary,
        String newFeatures,
        String bugFixes,
        String knownIssues,
        Instant releasedAt,
        Instant updatedAt
) {

    private static final int MAX_PATCH_NOTE_FIELD_LENGTH = 10000;

    public Release {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Objects.requireNonNull(releasedAt, "releasedAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        version = version.trim();
        if (version.isEmpty() || version.length() > 100) {
            throw new IllegalArgumentException("version must be between 1 and 100 characters");
        }
        summary = normalizePatchNoteField(summary, "summary");
        newFeatures = normalizePatchNoteField(newFeatures, "newFeatures");
        bugFixes = normalizePatchNoteField(bugFixes, "bugFixes");
        knownIssues = normalizePatchNoteField(knownIssues, "knownIssues");
    }

    public static Release create(
            UUID ownerId,
            UUID projectId,
            UUID deploymentId,
            String version,
            UUID backupId,
            Instant releasedAt
    ) {
        return new Release(
                UUID.randomUUID(),
                ownerId,
                projectId,
                deploymentId,
                version,
                backupId,
                null,
                null,
                null,
                null,
                releasedAt,
                releasedAt
        );
    }

    public static Release createManual(
            UUID ownerId,
            UUID projectId,
            String version,
            UUID backupId,
            String summary,
            String newFeatures,
            String bugFixes,
            String knownIssues
    ) {
        Instant now = Instant.now();
        return new Release(
                UUID.randomUUID(),
                ownerId,
                projectId,
                null,
                version,
                backupId,
                summary,
                newFeatures,
                bugFixes,
                knownIssues,
                now,
                now
        );
    }

    public Release withPatchNote(
            String summary,
            String newFeatures,
            String bugFixes,
            String knownIssues,
            Instant updatedAt
    ) {
        return new Release(
                id,
                ownerId,
                projectId,
                deploymentId,
                version,
                backupId,
                summary,
                newFeatures,
                bugFixes,
                knownIssues,
                releasedAt,
                updatedAt
        );
    }

    private static String normalizePatchNoteField(String value, String fieldName) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > MAX_PATCH_NOTE_FIELD_LENGTH) {
            throw new IllegalArgumentException(
                    fieldName + " must not exceed " + MAX_PATCH_NOTE_FIELD_LENGTH + " characters"
            );
        }
        return trimmed;
    }
}
