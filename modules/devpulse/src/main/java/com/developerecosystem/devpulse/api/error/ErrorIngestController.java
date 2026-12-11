package com.developerecosystem.devpulse.api.error;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.application.service.ErrorIngestionService;
import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/devpulse/ingest")
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ErrorIngestController {

    private static final String API_KEY_HEADER = "X-API-Key";

    private final ErrorIngestionService errorIngestionService;

    public ErrorIngestController(ErrorIngestionService errorIngestionService) {
        this.errorIngestionService = errorIngestionService;
    }

    @PostMapping("/errors")
    @ResponseStatus(HttpStatus.CREATED)
    public ErrorEventResponse ingest(
            @RequestHeader(value = API_KEY_HEADER, required = false) String apiKey,
            @Valid @RequestBody IngestErrorRequest request
    ) {
        ErrorEvent event = errorIngestionService.ingest(
                apiKey,
                request.level(),
                request.message(),
                request.stackTrace(),
                request.occurredAt()
        );
        return ErrorEventResponse.from(event);
    }
}
