package com.example.lab11;

public class InvalidCsvTaskRowException extends RuntimeException {
    private final int lineNumber;

    public InvalidCsvTaskRowException(int lineNumber, String reason) {
        super(reason);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}
