package com.developerecosystem.appdock.application.deployment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.developerecosystem.appdock.application.server.ServerNotFoundException;
import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentRepository;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import com.developerecosystem.appdock.domain.server.Environment;
import com.developerecosystem.appdock.domain.server.Server;
import com.developerecosystem.appdock.domain.server.ServerRepository;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeploymentServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID SERVER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID PREVIOUS_DEPLOYMENT_ID =
            UUID.fromString("55555555-5555-5555-5555-555555555555");

    @Mock
    private DeploymentRepository deploymentRepository;

    @Mock
    private ServerRepository serverRepository;

    @Mock
    private DeploymentEventPublisher eventPublisher;

    @Mock
    private ProjectAccessApi projectAccessApi;

    private DeploymentService deploymentService;

    @BeforeEach
    void setUp() {
        deploymentService = new DeploymentService(
                deploymentRepository,
                serverRepository,
                eventPublisher,
                Optional.of(projectAccessApi)
        );
    }

    @Test
    void createValidatesServerOwnershipAndPublishesEvent() {
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OWNER_ID))
                .willReturn(Optional.of(server()));
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(deploymentRepository.save(any(Deployment.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Deployment deployment = deploymentService.create(
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "  1.4.0  ",
                null
        );

        assertThat(deployment.id()).isNotNull();
        assertThat(deployment.ownerId()).isEqualTo(OWNER_ID);
        assertThat(deployment.serverId()).isEqualTo(SERVER_ID);
        assertThat(deployment.projectId()).isEqualTo(PROJECT_ID);
        assertThat(deployment.version()).isEqualTo("1.4.0");
        assertThat(deployment.status()).isEqualTo(DeploymentStatus.SUCCESS);
        assertThat(deployment.deployedAt()).isNotNull();
        then(eventPublisher).should().publish(deployment);
    }

    @Test
    void createDoesNotPublishEventForFailedDeployment() {
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OWNER_ID))
                .willReturn(Optional.of(server()));
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(deploymentRepository.save(any(Deployment.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Deployment deployment = deploymentService.create(
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.4.0",
                DeploymentStatus.FAILED
        );

        assertThat(deployment.status()).isEqualTo(DeploymentStatus.FAILED);
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void createRejectsProjectOwnedByAnotherUser() {
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OWNER_ID))
                .willReturn(Optional.of(server()));
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(false);

        assertThatThrownBy(() -> deploymentService.create(
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.4.0",
                DeploymentStatus.SUCCESS
        )).isInstanceOf(InvalidProjectReferenceException.class);

        then(deploymentRepository).should(never()).save(any());
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void createRejectsServerOwnedByAnotherUserAndDoesNotPublish() {
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> deploymentService.create(
                OTHER_OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.4.0",
                DeploymentStatus.SUCCESS
        )).isInstanceOf(ServerNotFoundException.class);

        then(deploymentRepository).should(never()).save(any());
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void createStoresLogOutputAndOwnedPreviousDeployment() {
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OWNER_ID))
                .willReturn(Optional.of(server()));
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(deploymentRepository.findByIdAndOwnerId(PREVIOUS_DEPLOYMENT_ID, OWNER_ID))
                .willReturn(Optional.of(deployment()));
        given(deploymentRepository.save(any(Deployment.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Deployment deployment = deploymentService.create(
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.5.0",
                DeploymentStatus.ROLLED_BACK,
                "  rollback to 1.4.0  ",
                PREVIOUS_DEPLOYMENT_ID
        );

        assertThat(deployment.logOutput()).isEqualTo("  rollback to 1.4.0  ");
        assertThat(deployment.previousDeploymentId()).isEqualTo(PREVIOUS_DEPLOYMENT_ID);
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void createRejectsPreviousDeploymentOwnedByAnotherUser() {
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OWNER_ID))
                .willReturn(Optional.of(server()));
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(deploymentRepository.findByIdAndOwnerId(PREVIOUS_DEPLOYMENT_ID, OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> deploymentService.create(
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.5.0",
                DeploymentStatus.SUCCESS,
                "log",
                PREVIOUS_DEPLOYMENT_ID
        )).isInstanceOf(DeploymentNotFoundException.class);

        then(deploymentRepository).should(never()).save(any());
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void createDelegatesExecutionToDeploymentExecutor() {
        DeploymentExecutor executor = deployment -> new DeploymentExecutor.DeploymentExecution(
                DeploymentStatus.FAILED,
                "executor log"
        );
        DeploymentService serviceWithExecutor = new DeploymentService(
                deploymentRepository,
                serverRepository,
                eventPublisher,
                Optional.of(projectAccessApi),
                executor
        );
        given(serverRepository.findByIdAndOwnerId(SERVER_ID, OWNER_ID))
                .willReturn(Optional.of(server()));
        given(projectAccessApi.isOwnedBy(PROJECT_ID, OWNER_ID)).willReturn(true);
        given(deploymentRepository.save(any(Deployment.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Deployment deployment = serviceWithExecutor.create(
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.5.0",
                DeploymentStatus.SUCCESS,
                null,
                null
        );

        assertThat(deployment.status()).isEqualTo(DeploymentStatus.FAILED);
        assertThat(deployment.logOutput()).isEqualTo("executor log");
        then(eventPublisher).shouldHaveNoInteractions();
    }

    @Test
    void listWithoutFiltersUsesOwnerQuery() {
        List<Deployment> deployments = List.of(deployment());
        given(deploymentRepository.findAll(OWNER_ID, null, null)).willReturn(deployments);

        assertThat(deploymentService.list(OWNER_ID, null, null))
                .containsExactlyElementsOf(deployments);
    }

    @Test
    void listFiltersByProject() {
        List<Deployment> deployments = List.of(deployment());
        given(deploymentRepository.findAll(OWNER_ID, PROJECT_ID, null)).willReturn(deployments);

        assertThat(deploymentService.list(OWNER_ID, PROJECT_ID, null))
                .containsExactlyElementsOf(deployments);
    }

    @Test
    void listFiltersByServer() {
        List<Deployment> deployments = List.of(deployment());
        given(deploymentRepository.findAll(OWNER_ID, null, SERVER_ID)).willReturn(deployments);

        assertThat(deploymentService.list(OWNER_ID, null, SERVER_ID))
                .containsExactlyElementsOf(deployments);
    }

    @Test
    void listFiltersByProjectAndServer() {
        List<Deployment> deployments = List.of(deployment());
        given(deploymentRepository.findAll(OWNER_ID, PROJECT_ID, SERVER_ID))
                .willReturn(deployments);

        assertThat(deploymentService.list(OWNER_ID, PROJECT_ID, SERVER_ID))
                .containsExactlyElementsOf(deployments);
    }

    private static Server server() {
        return new Server(
                SERVER_ID,
                OWNER_ID,
                "Production",
                "api.example.com",
                Environment.PROD,
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }

    private static Deployment deployment() {
        return new Deployment(
                PREVIOUS_DEPLOYMENT_ID,
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.4.0",
                DeploymentStatus.SUCCESS,
                Instant.parse("2026-01-01T00:00:00Z"),
                null,
                null
        );
    }
}
