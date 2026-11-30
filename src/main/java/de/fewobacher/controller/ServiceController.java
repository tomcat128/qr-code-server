package de.fewobacher.controller;

import com.google.zxing.WriterException;
import de.fewobacher.model.ErrorResponse;
import de.fewobacher.model.RequestCodeModel;
import de.fewobacher.service.QrCodeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@RestController
@Validated
@Tag(name = "QR codes", description = "Create QR codes as PNG images")
public class ServiceController
{
    final private static String CHARSET = "UTF-8";

    final private static String OUTPUT_FORMAT = "PNG";

    final private static String OUTPUT_FORMAT_MIME_TYPE = "image/png";

    private final QrCodeService service;

    public ServiceController(QrCodeService service)
    {
        this.service = service;
    }

    @Operation(
            summary = "Create a QR code",
            description = "Encodes `data` as QR code and returns it as PNG image in the response body.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = RequestCodeModel.class),
                            examples = {
                                    @ExampleObject(name = "URL", value = """
                                            {"data": "https://www.example.com", "errorLevel": "LOW", "imageSize": 200}"""),
                                    @ExampleObject(name = "WiFi", value = """
                                            {"data": "WIFI:T:WPA;S:Some_SSID;P:Some_Passphrase;;", "errorLevel": "HIGH", "imageSize": 400}"""),
                                    @ExampleObject(name = "EPC QR code (Girocode)", value = """
                                            {"data": "BCD\\n002\\n1\\nSCT\\n\\nFewo Muster GmbH\\nDE89370400440532013000\\nEUR450.00\\n\\n\\nRechnung 2026-0042", "errorLevel": "MEDIUM", "imageSize": 300}""")
                            })))
    @ApiResponse(responseCode = "200", description = "QR code as PNG image",
            content = @Content(mediaType = OUTPUT_FORMAT_MIME_TYPE,
                    schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "400", description = "Malformed JSON, missing field or invalid error level",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "Credentials missing or wrong (only if Basic Auth is configured). "
            + "The body is empty.",
            headers = @Header(name = "WWW-Authenticate", description = "Basic realm=\"Realm\", charset=\"UTF-8\"",
                    schema = @Schema(type = "string")),
            content = @Content)
    @PostMapping
    public ResponseEntity<byte[]> create(@Valid @RequestBody RequestCodeModel request) throws IOException, WriterException
    {
        BufferedImage bufferedImage = service.createQR(
                request.getData(),
                CHARSET,
                request.getErrorLevel(),
                request.getImageSize(),
                request.getImageSize());

        // Prepare output
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(bufferedImage, OUTPUT_FORMAT, bos);
        return ResponseEntity
                .ok()
                .header("Content-type", OUTPUT_FORMAT_MIME_TYPE)
                .body(bos.toByteArray());
    }
}
