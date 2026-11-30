package de.fewobacher.model;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Documents the error body returned by Spring Boot. It is not used at runtime.
 */
@Schema(description = "Error details returned by the server")
public record ErrorResponse(
        @Schema(example = "2026-11-30T10:13:33.506Z") String timestamp,
        @Schema(example = "400") int status,
        @Schema(example = "Bad Request") String error,
        @Schema(example = "/") String path)
{
}
