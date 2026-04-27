package com.cpt202.backend.exception;

import com.cpt202.backend.dto.Result;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException exception) {
        return Result.failure(400, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError();
        return Result.failure(400, fieldError == null ? "Invalid request" : fieldError.getDefaultMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        String parameterName = exception.getName() == null ? "parameter" : exception.getName();
        return Result.failure(400, "Invalid " + parameterName + " value");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolation(ConstraintViolationException exception) {
        log.warn("Constraint violation", exception);
        String message = exception.getMessage();
        return Result.failure(400, (message == null || message.isBlank()) ? "Request validation failed" : message);
    }

    @ExceptionHandler(TransactionSystemException.class)
    public Result<Void> handleTransactionSystemException(TransactionSystemException exception) {
        log.error("Transaction system exception", exception);
        String message = mostSpecificMessage(exception);
        return Result.failure(400, (message == null || message.isBlank()) ? "Request could not be persisted" : message);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<Void> handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        log.error("Data integrity violation", exception);
        String message = mostSpecificMessage(exception);
        return Result.failure(400, (message == null || message.isBlank()) ? "Request violates data integrity constraints" : message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException exception) {
        String message = exception.getMostSpecificCause() == null ? null : exception.getMostSpecificCause().getMessage();
        if (message != null && !message.isBlank()) {
            return Result.failure(400, message);
        }
        return Result.failure(400, "Invalid request");
    }

    private String mostSpecificMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
