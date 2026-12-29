package com.refrun.error;

/** The request is valid but clashes with the current data. Becomes HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
