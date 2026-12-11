package com.developerecosystem.core.api.module;

import com.developerecosystem.core.application.module.ModuleRegistryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/core/modules")
public class ModuleController {

    private final ModuleRegistryService moduleRegistryService;

    public ModuleController(ModuleRegistryService moduleRegistryService) {
        this.moduleRegistryService = moduleRegistryService;
    }

    @GetMapping
    public List<ModuleStatusResponse> list() {
        return moduleRegistryService.listModules().stream()
                .map(ModuleStatusResponse::from)
                .toList();
    }
}
