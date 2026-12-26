package com.flavio.appointment_booking_api.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

        private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

        @ExceptionHandler(BusinessException.class)
        public ResponseEntity<ApiError> handleBusinessException(
                        BusinessException ex,
                        HttpServletRequest request) {
                HttpStatus status = ex.getStatus();

                ApiError error = new ApiError(
                                LocalDateTime.now(),
                                status.value(),
                                status.getReasonPhrase(),
                                ex.getMessage(),
                                request.getRequestURI());

                return ResponseEntity.status(status).body(error);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiError> handleValidationException(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest request) {
                String message = ex.getBindingResult()
                                .getFieldErrors()
                                .stream()
                                .findFirst()
                                .map(fieldError -> fieldError.getDefaultMessage())
                                .orElse("Validation error");

                return buildError(
                                HttpStatus.BAD_REQUEST,
                                "Validation Error",
                                message,
                                request);
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ApiError> handleInvalidRequestBody(
                        HttpMessageNotReadableException ex,
                        HttpServletRequest request) {
                return buildError(
                                HttpStatus.BAD_REQUEST,
                                "Bad Request",
                                "Invalid request body",
                                request);
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ApiError> handleDataIntegrity(
                        DataIntegrityViolationException ex,
                        HttpServletRequest request) {
                return buildError(
                                HttpStatus.CONFLICT,
                                "Conflict",
                                "The request conflicts with existing data",
                                request);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiError> handleGenericException(
                        Exception ex,
                        HttpServletRequest request) {
                logger.error("Unexpected application error", ex);

                return buildError(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Internal Server Error",
                                "An unexpected error occurred",
                                request);
        }

        private ResponseEntity<ApiError> buildError(
                        HttpStatus status,
                        String errorMessage,
                        String message,
                        HttpServletRequest request) {
                ApiError error = new ApiError(
                                LocalDateTime.now(),
                                status.value(),
                                errorMessage,
                                message,
                                request.getRequestURI());

                return ResponseEntity.status(status).body(error);
        }
}
