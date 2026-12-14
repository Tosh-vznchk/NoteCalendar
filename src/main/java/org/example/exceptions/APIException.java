package org.example.exceptions;

/**
 * Бросается внутри при сбоях обращения к API.
 */
public class APIException extends RuntimeException {

    public APIException(String message, Throwable cause) {
        super(message, cause);
    }
}
