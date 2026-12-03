package com.example.lab12;

import org.springframework.http.HttpStatus;

public class Lab12ReportException extends RuntimeException {
    private final HttpStatus status;

    public Lab12ReportException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public Lab12ReportException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
