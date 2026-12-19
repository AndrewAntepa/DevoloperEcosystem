package com.developerecosystem.devpulse.api.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.api.error.ErrorEventResponse;
import com.developerecosystem.devpulse.application.service.CreatedService;
import com.developerecosystem.devpulse.application.service.MonitoredServiceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/devpulse/services")
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MonitoredServiceController {

    private final MonitoredServiceService monitoredServiceService;

    public MonitoredServiceController(MonitoredServiceService monitoredServiceService) {
        this.monitoredServiceService = monitoredServiceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedServiceResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateServiceRequest request
    ) {
        CreatedService created = monitoredServiceService.createService(
                currentUserId(authentication),
                request.projectId(),
                request.name()
        );
        return CreatedServiceResponse.from(created);
    }

    @GetMapping
    public List<ServiceResponse> list(
            Authentication authentication,
            @RequestParam(required = false) UUID projectId
    ) {
        return monitoredServiceService.listServices(currentUserId(authentication), projectId).stream()
                .map(ServiceResponse::from)
                .toList();
    }

    @PostMapping("/{serviceId}/rotate-key")
    public CreatedServiceResponse rotateKey(
            Authentication authentication,
            @PathVariable UUID serviceId
    ) {
        CreatedService rotated = monitoredServiceService.rotateKey(
                currentUserId(authentication),
                serviceId
        );
        return CreatedServiceResponse.from(rotated);
    }

    @PostMapping("/{serviceId}/revoke-key")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeKey(
            Authentication authentication,
            @PathVariable UUID serviceId
    ) {
        monitoredServiceService.revokeKey(currentUserId(authentication), serviceId);
    }

    @GetMapping("/{serviceId}/errors")
    public List<ErrorEventResponse> errors(
            Authentication authentication,
            @PathVariable UUID serviceId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size
    ) {
        return monitoredServiceService
                .listErrors(currentUserId(authentication), serviceId, page, size).stream()
                .map(ErrorEventResponse::from)
                .toList();
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
