package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.appdock.application.deployment.DeploymentService;
import com.developerecosystem.core.application.module.ModuleRegistryService;
import com.developerecosystem.core.application.module.ModuleStatus;
import com.developerecosystem.devvault.application.project.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "ecosystem.modules.appdock.enabled=false")
@ActiveProfiles("test")
class AppDockDisabledIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ModuleRegistryService moduleRegistryService;

    @Test
    void startsWithoutAppDockAndKeepsOtherModulesWorking() {
        assertThat(applicationContext.getBeanNamesForType(DeploymentService.class)).isEmpty();
        assertThat(applicationContext.getBeanNamesForType(ProjectService.class)).isNotEmpty();
        assertThat(moduleRegistryService.listModules()).contains(
                new ModuleStatus("appdock", false),
                new ModuleStatus("devvault", true)
        );
    }
}
