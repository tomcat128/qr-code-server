package de.fewobacher.model;

import de.fewobacher.constant.ErrorLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Content and settings of the QR code to create")
public class RequestCodeModel
{
    @NotNull
    @Schema(description = "Width and height of the square PNG image in pixels",
            example = "300", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    Integer imageSize;

    @NotNull
    @Schema(description = "Content of the QR code, encoded as UTF-8. See the formats table in the API description.",
            example = "https://www.example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    String data;

    @NotNull
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    ErrorLevel errorLevel;
}
