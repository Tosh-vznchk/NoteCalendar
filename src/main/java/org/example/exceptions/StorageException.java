package org.example.exceptions;

/**
 * Бросается при ошибках чтения/записи json-файла.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}