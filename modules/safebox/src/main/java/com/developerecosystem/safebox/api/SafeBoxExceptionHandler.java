package com.developerecosystem.safebox.api;

import com.developerecosystem.safebox.application.backup.BackupNotFoundException;
import com.developerecosystem.safebox.application.backup.InvalidProjectReferenceException;
import com.developerecosystem.safebox.application.release.ReleaseNotFoundException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(0)
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SafeBoxExceptionHandler {

    @ExceptionHandler(InvalidProjectReferenceException.class)
    public ProblemDetail handleInvalidProjectReference(InvalidProjectReferenceException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Project not found");
        return problem;
    }

    @ExceptionHandler(BackupNotFoundException.class)
    public ProblemDetail handleBackupNotFound(BackupNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Backup not found");
        return problem;
    }

    @ExceptionHandler(ReleaseNotFoundException.class)
    public ProblemDetail handleReleaseNotFound(ReleaseNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Release not found");
        return problem;
    }
}
