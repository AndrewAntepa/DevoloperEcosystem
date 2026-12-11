package com.developerecosystem.appdock.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.server.ServerNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AppDockExceptionHandler {

    @ExceptionHandler(ServerNotFoundException.class)
    public ProblemDetail handleServerNotFound(ServerNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Server not found");
        return problem;
    }
}
