package com.developerecosystem.devvault.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devvault.domain.project.Project;
import com.developerecosystem.devvault.domain.project.ProjectRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.devvault", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProjectRepositoryAdapter implements ProjectRepository {

    private final ProjectJpaRepository projectJpaRepository;

    public ProjectRepositoryAdapter(ProjectJpaRepository projectJpaRepository) {
        this.projectJpaRepository = projectJpaRepository;
    }

    @Override
    public Project save(Project project) {
        return projectJpaRepository.save(ProjectJpaEntity.fromDomain(project)).toDomain();
    }

    @Override
    public Optional<Project> findByIdAndOwnerId(UUID id, UUID ownerId) {
        return projectJpaRepository.findByIdAndOwnerId(id, ownerId)
                .map(ProjectJpaEntity::toDomain);
    }

    @Override
    public List<Project> findAllByOwnerId(UUID ownerId) {
        return projectJpaRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(ProjectJpaEntity::toDomain)
                .toList();
    }

    @Override
    public void delete(Project project) {
        projectJpaRepository.deleteById(project.id());
    }
}
