package com.developerecosystem.devpulse.application.service;

public class IngestRateLimitExceededException extends RuntimeException {

    public IngestRateLimitExceededException(int limit) {
        super("Ingest rate limit exceeded: maximum %d requests per minute".formatted(limit));
    }
}
