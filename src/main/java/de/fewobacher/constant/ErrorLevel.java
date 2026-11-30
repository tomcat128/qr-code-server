package de.fewobacher.constant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Error correction level: share of the QR code that can be damaged while staying readable. "
        + "LOW ~7 %, MEDIUM ~15 %, QUARTILE ~25 %, HIGH ~30 %. Higher levels produce denser codes. "
        + "EPC QR codes (Girocode) require MEDIUM.",
        example = "MEDIUM")
public enum ErrorLevel
{
    LOW,
    MEDIUM,
    QUARTILE,
    HIGH
}
