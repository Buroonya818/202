package com.cpt202.backend.exception;

import com.cpt202.backend.dto.Result;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public Result<Void> handleIllegalArgument(IllegalArgumentException exception) {
        return Result.failure(400, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidation(MethodArgumentNotValidException exception) {
        FieldError fieldError = exception.getBindingResult().getFieldError();
        return Result.failure(400, fieldError == null ? "Invalid request" : fieldError.getDefaultMessage());
    }

    @ExceptionHandler({ ConstraintViolationException.class, HttpMessageNotReadableException.class })
    public Result<Void> handleBadRequest(Exception exception) {
        return Result.failure(400, "Invalid request");
    }
}
