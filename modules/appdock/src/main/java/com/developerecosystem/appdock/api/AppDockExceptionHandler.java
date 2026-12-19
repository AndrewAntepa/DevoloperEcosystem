package com.developerecosystem.appdock.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.deployment.DeploymentNotFoundException;
import com.developerecosystem.appdock.application.deployment.InvalidProjectReferenceException;
import com.developerecosystem.appdock.application.server.ServerNotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(0)
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AppDockExceptionHandler {

    @ExceptionHandler(InvalidProjectReferenceException.class)
    public ProblemDetail handleInvalidProjectReference(InvalidProjectReferenceException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Project not found");
        return problem;
    }

    @ExceptionHandler(DeploymentNotFoundException.class)
    public ProblemDetail handleDeploymentNotFound(DeploymentNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Deployment not found");
        return problem;
    }

    @ExceptionHandler(ServerNotFoundException.class)
    public ProblemDetail handleServerNotFound(ServerNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Server not found");
        return problem;
    }
}
