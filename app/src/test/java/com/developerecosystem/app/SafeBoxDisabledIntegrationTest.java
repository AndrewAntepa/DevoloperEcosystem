package com.developerecosystem.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.core.application.module.ModuleRegistryService;
import com.developerecosystem.core.application.module.ModuleStatus;
import com.developerecosystem.devvault.application.project.ProjectService;
import com.developerecosystem.safebox.application.release.ReleaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "ecosystem.modules.safebox.enabled=false")
@ActiveProfiles("test")
class SafeBoxDisabledIntegrationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private ModuleRegistryService moduleRegistryService;

    @Test
    void startsWithoutSafeBoxAndKeepsOtherModulesWorking() {
        assertThat(applicationContext.getBeanNamesForType(ReleaseService.class)).isEmpty();
        assertThat(applicationContext.getBeanNamesForType(ProjectService.class)).isNotEmpty();
        assertThat(moduleRegistryService.listModules()).contains(
                new ModuleStatus("safebox", false),
                new ModuleStatus("devvault", true)
        );
    }
}
