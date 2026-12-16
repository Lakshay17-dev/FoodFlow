package com.foodflow.messaging;

/** An event that cannot be processed, such as malformed JSON or an invalid payload. */
public class EventParseException extends RuntimeException {

    public EventParseException(String message, Throwable cause) {
        super(message, cause);
    }
}