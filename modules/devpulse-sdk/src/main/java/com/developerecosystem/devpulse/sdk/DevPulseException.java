package com.developerecosystem.devpulse.sdk;

public class DevPulseException extends RuntimeException {

    public DevPulseException(String message) {
        super(message);
    }

    public DevPulseException(String message, Throwable cause) {
        super(message, cause);
    }
}
