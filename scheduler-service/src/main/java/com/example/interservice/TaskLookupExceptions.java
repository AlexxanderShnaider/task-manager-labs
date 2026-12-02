package com.example.interservice;

public final class TaskLookupExceptions {

    private TaskLookupExceptions() {}

    public static class NotFound extends RuntimeException {
        public NotFound(String message) {
            super(message);
        }
    }

    public static class Unavailable extends RuntimeException {
        public Unavailable(String message) {
            super(message);
        }
    }

    public static class CircuitOpen extends RuntimeException {
        public CircuitOpen(String message) {
            super(message);
        }
    }
}
