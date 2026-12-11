package com.developerecosystem.core.application.module;

import java.util.List;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class ModuleRegistryService {

    private static final List<String> MODULES = List.of(
            "devvault",
            "devpulse",
            "appdock",
            "safebox"
    );

    private final Environment environment;

    public ModuleRegistryService(Environment environment) {
        this.environment = environment;
    }

    public List<ModuleStatus> listModules() {
        return MODULES.stream()
                .map(module -> new ModuleStatus(module, isEnabled(module)))
                .toList();
    }

    private boolean isEnabled(String module) {
        return environment.getProperty(
                "ecosystem.modules." + module + ".enabled",
                Boolean.class,
                true
        );
    }
}
