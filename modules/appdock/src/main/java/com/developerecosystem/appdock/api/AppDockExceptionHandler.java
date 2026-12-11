package com.developerecosystem.appdock.api;

import com.developerecosystem.appdock.application.server.ServerNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class AppDockExceptionHandler {

    @ExceptionHandler(ServerNotFoundException.class)
    public ProblemDetail handleServerNotFound(ServerNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Server not found");
        return problem;
    }
}
