package com.zubova.library.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ApplicationExceptionHandler {

    private static final String SQL_STATE_UNIQUE_VIOLATION = "23505";
    private static final String SQL_STATE_FOREIGN_KEY_VIOLATION = "23503";
    private static final String SQL_STATE_H2_PARENT_MISSING = "23506";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Request validation failed"
        );
        problem.setTitle("Invalid request");

        Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fieldError -> Objects.requireNonNullElse(
                                fieldError.getDefaultMessage(),
                                "Invalid value"
                        ),
                        (first, second) -> first
                ));
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(InvalidLoanRequestException.class)
    ProblemDetail invalidLoanRequest(InvalidLoanRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid loan request");
        return problem;
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail optimisticLockConflict(OptimisticLockingFailureException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "The resource was changed by another request. Reload it and try again."
        );
        problem.setTitle("Concurrent modification");
        return problem;
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail resourceNotFoundHandler(ResourceNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );
        problem.setTitle("Resource not found");
        return problem;
    }

    @ExceptionHandler(ResourceConflictException.class)
    ProblemDetail resourceConflictHandler(ResourceConflictException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                ex.getMessage()
        );
        problem.setTitle("Resource conflict");
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        if (ex.getMostSpecificCause() instanceof SQLException sqlException) {
            String sqlState = sqlException.getSQLState();

            if (SQL_STATE_UNIQUE_VIOLATION.equals(sqlState)) {
                return ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        "A resource with the same unique value already exists"
                );
            }
            if (SQL_STATE_FOREIGN_KEY_VIOLATION.equals(sqlState) || SQL_STATE_H2_PARENT_MISSING.equals(sqlState)) {
                return ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        "The operation conflicts with related resources"
                );
            }
        }
        log.error("Unexpected database integrity violation: type={}, stackTrace={}",
                ex.getClass().getName(), Arrays.toString(ex.getStackTrace()));
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected database error occurred"
        );
    }

    @ExceptionHandler(InvalidSortFieldException.class)
    ProblemDetail handleInvalidSortField(InvalidSortFieldException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()
        );
    }

}