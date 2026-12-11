package com.developerecosystem.core.api.module;

import com.developerecosystem.core.application.module.ModuleStatus;

public record ModuleStatusResponse(String name, boolean enabled) {

    public static ModuleStatusResponse from(ModuleStatus module) {
        return new ModuleStatusResponse(module.name(), module.enabled());
    }
}
