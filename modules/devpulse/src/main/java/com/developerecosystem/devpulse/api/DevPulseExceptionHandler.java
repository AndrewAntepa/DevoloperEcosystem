package com.developerecosystem.devpulse.api;

import com.developerecosystem.devpulse.application.service.InvalidApiKeyException;
import com.developerecosystem.devpulse.application.service.ServiceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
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
}
