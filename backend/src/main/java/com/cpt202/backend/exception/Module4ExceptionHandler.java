package com.cpt202.backend.exception;

import com.cpt202.backend.controller.Module4StudentController;
import com.cpt202.backend.dto.module4.Module4ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = Module4StudentController.class)
public class Module4ExceptionHandler {

    @ExceptionHandler(Module4ApiException.class)
    public ResponseEntity<Module4ErrorResponse> handleModule4ApiException(Module4ApiException exception) {
        return ResponseEntity.status(exception.getStatus()).body(
            Module4ErrorResponse.builder()
                .code(exception.getCode())
                .message(exception.getMessage())
                .details(exception.getDetails())
                .timestamp(LocalDateTime.now())
                .nextAction(exception.getNextAction())
                .build()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Module4ErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<String> details = exception.getBindingResult().getAllErrors().stream()
            .map(error -> {
                if (error instanceof FieldError fieldError) {
                    return fieldError.getField() + ": " + error.getDefaultMessage();
                }
                return error.getDefaultMessage();
            })
            .toList();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            Module4ErrorResponse.builder()
                .code("validation_error")
                .message("The request payload failed validation.")
                .details(details)
                .timestamp(LocalDateTime.now())
                .nextAction("Review the highlighted fields and submit the request again.")
                .build()
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Module4ErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
        List<String> details = exception.getConstraintViolations().stream()
            .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
            .toList();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
            Module4ErrorResponse.builder()
                .code("validation_error")
                .message("The request parameters failed validation.")
                .details(details)
                .timestamp(LocalDateTime.now())
                .nextAction("Adjust the request parameters and try again.")
                .build()
        );
    }
}
