package com.developerecosystem.devpulse.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.application.service.IngestRateLimitExceededException;
import com.developerecosystem.devpulse.application.service.InvalidApiKeyException;
import com.developerecosystem.devpulse.application.service.ServiceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DevPulseExceptionHandler {

    @ExceptionHandler(ServiceNotFoundException.class)
    public ProblemDetail handleServiceNotFound(ServiceNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Service not found");
        return problem;
    }

    @ExceptionHandler(InvalidApiKeyException.class)
    public ProblemDetail handleInvalidApiKey(InvalidApiKeyException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
        problem.setTitle("Invalid API key");
        return problem;
    }

    @ExceptionHandler(IngestRateLimitExceededException.class)
    public ProblemDetail handleRateLimitExceeded(IngestRateLimitExceededException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getMessage()
        );
        problem.setTitle("Too Many Requests");
        return problem;
    }
}
