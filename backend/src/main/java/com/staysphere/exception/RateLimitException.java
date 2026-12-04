package com.staysphere.exception;

/** Too many failed sign-in attempts for one identifier in the current window. */
public class RateLimitException extends RuntimeException {

    public RateLimitException(String message) {
        super(message);
    }
}
