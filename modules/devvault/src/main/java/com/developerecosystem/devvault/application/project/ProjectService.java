package com.developerecosystem.devvault.application.project;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devvault.domain.project.Project;
import com.developerecosystem.devvault.domain.project.ProjectRepository;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.devvault", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProjectService implements ProjectAccessApi {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public Project create(UUID ownerId, String name, String description, String repoUrl) {
        return projectRepository.save(Project.create(ownerId, name, description, repoUrl));
    }

    @Transactional(readOnly = true)
    public List<Project> list(UUID ownerId) {
        return projectRepository.findAllByOwnerId(ownerId);
    }

    @Transactional(readOnly = true)
    public Project get(UUID ownerId, UUID projectId) {
        return findOwnedProject(ownerId, projectId);
    }

    public Project update(UUID ownerId, UUID projectId, String name, String description, String repoUrl) {
        Project project = findOwnedProject(ownerId, projectId);

        Project updated = project.update(
                name != null ? name : project.name(),
                description != null ? description : project.description(),
                repoUrl != null ? repoUrl : project.repoUrl(),
                Instant.now()
        );
        return projectRepository.save(updated);
    }

    public void delete(UUID ownerId, UUID projectId) {
        projectRepository.delete(findOwnedProject(ownerId, projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOwnedBy(UUID projectId, UUID ownerId) {
        return projectRepository.findByIdAndOwnerId(projectId, ownerId).isPresent();
    }

    private Project findOwnedProject(UUID ownerId, UUID projectId) {
        return projectRepository.findByIdAndOwnerId(projectId, ownerId)
                .orElseThrow(() -> new ProjectNotFoundException(projectId));
    }
}
