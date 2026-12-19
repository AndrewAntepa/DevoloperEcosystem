package com.developerecosystem.shared.project;

import java.util.UUID;

/**
 * Cross-module ownership check for logical project references.
 * Modules use this to ensure a project id belongs to the current user
 * without depending on DevVault internals.
 */
public interface ProjectAccessApi {

    boolean isOwnedBy(UUID projectId, UUID ownerId);
}
