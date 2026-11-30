package de.fewobacher.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Status", description = "Availability of the server")
public class HelloController
{
    @Operation(summary = "Check availability",
            description = "Returns a short text if the server is running. Suitable as health check.")
    @ApiResponse(responseCode = "200", description = "Server is running",
            content = @Content(mediaType = "text/plain",
                    examples = @ExampleObject(value = "QR Code Server is up and running!")))
    @GetMapping("/hello")
    public ResponseEntity<String> sayHello()
    {
        return ResponseEntity.ok("QR Code Server is up and running!");
    }
}
