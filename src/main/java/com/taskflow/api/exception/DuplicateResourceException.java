package com.taskflow.api.exception;

// Reto 4.1 - Consigna 2
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
