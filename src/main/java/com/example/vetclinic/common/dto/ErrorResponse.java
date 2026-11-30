package com.example.vetclinic.common.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** The consistent error body the guide asks for. fieldErrors is only filled for validation errors. */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {
}
