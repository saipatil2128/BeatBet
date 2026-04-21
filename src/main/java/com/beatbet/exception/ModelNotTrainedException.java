package com.beatbet.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a prediction is requested but no trained model exists yet.
 */
@ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
public class ModelNotTrainedException extends RuntimeException {

    public ModelNotTrainedException(String message) {
        super(message);
    }

    public ModelNotTrainedException(String message, Throwable cause) {
        super(message, cause);
    }
}
