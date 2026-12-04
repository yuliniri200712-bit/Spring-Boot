package com.taskflow.api.exception;

/**
 * Se lanza cuando el usuario o la contraseña del login son incorrectos (HTTP 401).
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
