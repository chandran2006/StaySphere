package com.staysphere.exception;

/** A conflict with current data (duplicate, overlapping booking, wrong state); maps to HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
