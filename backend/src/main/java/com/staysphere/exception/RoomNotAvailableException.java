package com.staysphere.exception;

/** Mirrors the Oracle user-defined exception E_ROOM_NOT_AVAILABLE (-20001). */
public class RoomNotAvailableException extends ConflictException {
    public RoomNotAvailableException(String message) {
        super(message);
    }
}
