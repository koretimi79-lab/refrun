package com.refrun.error;

/** Becomes HTTP 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String what, Long id) {
        super(what + " " + id + " was not found");
    }
}
