package com.beatbet.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when the Spotify CSV dataset cannot be loaded or parsed.
 */
@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class DatasetLoadException extends RuntimeException {

    public DatasetLoadException(String message) {
        super(message);
    }

    public DatasetLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
