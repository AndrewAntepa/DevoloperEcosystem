package com.developerecosystem.devvault.domain.project;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository {

    Project save(Project project);

    Optional<Project> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<Project> findAllByOwnerId(UUID ownerId);

    void delete(Project project);
}
