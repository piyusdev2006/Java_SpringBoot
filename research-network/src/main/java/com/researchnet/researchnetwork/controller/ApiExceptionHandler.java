package com.researchnet.researchnetwork.controller;

import com.researchnet.researchnetwork.exception.TorrentNotFoundException;
import com.researchnet.researchnetwork.exception.TorrentConflictException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<Map<String, Object>> handleValidationError(
                        MethodArgumentNotValidException exception) {
                Map<String, String> fieldErrors = new LinkedHashMap<>();
                for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
                        fieldErrors.merge(
                                        fieldError.getField(),
                                        fieldError.getDefaultMessage(),
                                        (existing, next) -> existing + "; " + next
                        );
                }

                Map<String, Object> body = new LinkedHashMap<>();
                body.put("error", "Bad Request");
                body.put("message", "Request validation failed");
                body.put("fieldErrors", fieldErrors);

                return ResponseEntity.badRequest().body(body);
        }

        @ExceptionHandler(TorrentConflictException.class)
        public ResponseEntity<Map<String, String>> handleTorrentConflict(
                        TorrentConflictException exception) {

                return ResponseEntity
                                .status(HttpStatus.CONFLICT)
                                .body(Map.of(
                                                "error", "Conflict",
                                                "message", exception.getMessage()
                                ));
        }

        @ExceptionHandler(TorrentNotFoundException.class)
        public ResponseEntity<Map<String, String>> handleTorrentNotFound(
                        TorrentNotFoundException exception) {

                return ResponseEntity
                                .status(HttpStatus.NOT_FOUND)
                                .body(Map.of(
                                                "error", "Not Found",
                                                "message", exception.getMessage()
                                ));
        }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(
            IllegalArgumentException exception) {

        return ResponseEntity
                .badRequest()
                .body(Map.of(
                        "error", "Bad Request",
                        "message", exception.getMessage()
                ));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleEngineError(
            IllegalStateException exception) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Service Unavailable",
                        "message", exception.getMessage()
                ));
    }
}