package com.staysphere.exception;

/** The credentials were correct but the account is not allowed to sign in. */
public class AccountStatusException extends RuntimeException {

    public AccountStatusException(String message) {
        super(message);
    }
}
