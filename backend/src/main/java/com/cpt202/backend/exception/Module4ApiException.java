package com.cpt202.backend.exception;

import java.util.List;
import org.springframework.http.HttpStatus;

public class Module4ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<String> details;
    private final String nextAction;

    public Module4ApiException(
        HttpStatus status,
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
        this.nextAction = nextAction;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public List<String> getDetails() {
        return details;
    }

    public String getNextAction() {
        return nextAction;
    }

    public static Module4ApiException unauthorized(
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        return new Module4ApiException(HttpStatus.UNAUTHORIZED, code, message, details, nextAction);
    }

    public static Module4ApiException forbidden(
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        return new Module4ApiException(HttpStatus.FORBIDDEN, code, message, details, nextAction);
    }

    public static Module4ApiException badRequest(
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        return new Module4ApiException(HttpStatus.BAD_REQUEST, code, message, details, nextAction);
    }

    public static Module4ApiException notFound(
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        return new Module4ApiException(HttpStatus.NOT_FOUND, code, message, details, nextAction);
    }

    public static Module4ApiException conflict(
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        return new Module4ApiException(HttpStatus.CONFLICT, code, message, details, nextAction);
    }

    public static Module4ApiException gone(
        String code,
        String message,
        List<String> details,
        String nextAction
    ) {
        return new Module4ApiException(HttpStatus.GONE, code, message, details, nextAction);
    }
}
