package com.esd.specialisation;

/** An expected error that is returned to the client as JSON {"error": message} with the given status. */
public class ApiException extends RuntimeException {
    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() { return status; }
}
