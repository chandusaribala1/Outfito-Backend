package com.outfito.backend.exception;

import com.outfito.backend.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
    var fields =
        ex.getBindingResult().getFieldErrors().stream()
            .collect(
                Collectors.toMap(
                    e -> e.getField(),
                    e -> e.getDefaultMessage() == null ? "Invalid value" : e.getDefaultMessage(),
                    (a, b) -> a));
    return error(HttpStatus.BAD_REQUEST, "Validation failed.", req, fields);
  }

  @ExceptionHandler({
    BadRequestException.class,
    IllegalArgumentException.class,
    org.springframework.http.converter.HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class
  })
  ResponseEntity<ApiError> badRequest(RuntimeException ex, HttpServletRequest req) {
    return error(HttpStatus.BAD_REQUEST, ex.getMessage(), req, Map.of());
  }

  @ExceptionHandler({BadCredentialsException.class, MissingRequestHeaderException.class})
  ResponseEntity<ApiError> unauthorized(Exception ex, HttpServletRequest req) {
    return error(
        HttpStatus.UNAUTHORIZED,
        "We could not find an account with those details. Check your email and password.",
        req,
        Map.of());
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ApiError> forbidden(Exception ex, HttpServletRequest req) {
    return error(HttpStatus.FORBIDDEN, "You do not have permission to do that.", req, Map.of());
  }

  @ExceptionHandler(ResourceNotFoundException.class)
  ResponseEntity<ApiError> notFound(Exception ex, HttpServletRequest req) {
    return error(HttpStatus.NOT_FOUND, ex.getMessage(), req, Map.of());
  }

  @ExceptionHandler({
    DuplicateEmailException.class,
    InsufficientStockException.class,
    OptimisticLockingFailureException.class,
    DataIntegrityViolationException.class
  })
  ResponseEntity<ApiError> conflict(Exception ex, HttpServletRequest req) {
    String msg =
        ex instanceof OptimisticLockingFailureException lock
            ? "Someone else just bought this item. Please try again."
            : ex instanceof DataIntegrityViolationException
                ? "An account with this email already exists."
                : ex.getMessage();
    return error(HttpStatus.CONFLICT, msg, req, Map.of());
  }

  @ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
  ResponseEntity<ApiError> constraint(Exception ex, HttpServletRequest req) {
    return error(HttpStatus.BAD_REQUEST, "Validation failed.", req, Map.of());
  }

  @ExceptionHandler(PaymentFailedException.class)
  ResponseEntity<ApiError> payment(Exception ex, HttpServletRequest req) {
    return error(HttpStatus.PAYMENT_REQUIRED, ex.getMessage(), req, Map.of());
  }

  @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
  public org.springframework.http.ResponseEntity<Void> missingResource() {
    return org.springframework.http.ResponseEntity.notFound().build();
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> unexpected(Exception ex, HttpServletRequest req) {
    log.error("Unexpected request failure", ex);
    return error(
        HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.", req, Map.of());
  }

  private ResponseEntity<ApiError> error(
      HttpStatus status, String msg, HttpServletRequest req, Map<String, String> fields) {
    return ResponseEntity.status(status)
        .body(
            new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                msg,
                req.getRequestURI(),
                fields));
  }
}
