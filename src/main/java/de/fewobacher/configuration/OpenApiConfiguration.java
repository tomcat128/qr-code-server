package de.fewobacher.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
public class OpenApiConfiguration
{
    static final String BASIC_AUTH = "basicAuth";

    private static final String DESCRIPTION = """
            Creates QR codes as PNG images. This document describes how other services can integrate
            the QR code server.

            ## Quick start

            ```
            curl -X POST 'http://<host>:8080/' \\
              -u '<user>:<password>' \\
              -H 'Content-Type: application/json' \\
              -H 'Accept: image/png, application/json' \\
              -d '{"data":"https://www.example.com","errorLevel":"MEDIUM","imageSize":300}' \\
              -o qr-code.png
            ```

            ## Authentication

            If the server is configured with `security.basic-auth.username` and `security.basic-auth.password`,
            **every** endpoint requires HTTP Basic Auth. Without credentials all endpoints are open.
            Unauthenticated requests are answered with `401 Unauthorized` and an empty body.

            ## Request and response

            * Send the request as JSON with `Content-Type: application/json`.
            * The response body of a successful request is the raw PNG image (`Content-Type: image/png`),
              not JSON and not Base64.
            * Send `Accept: image/png, application/json`. If only `image/png` is accepted, the server cannot
              return the JSON error details and the body of an error response is empty.
            * `data` is encoded as UTF-8, so umlauts and symbols like `€` are supported.
            * `imageSize` is the width and height of the square image in pixels. Values between 100 and 2000
              are recommended. The image cannot be smaller than the QR code itself, so very small values
              produce an image larger than requested.
            * Status `400` means the JSON is malformed, a required field is missing or `errorLevel` is not
              one of the allowed values.

            ## Formats for `data`

            The server encodes `data` as it is. To create a QR code of a specific type, the client must build
            the content in the matching format:

            | Type | Format of `data` |
            |---|---|
            | URL | `https://www.example.com` |
            | WiFi | `WIFI:T:WPA;S:<SSID>;P:<password>;;` (escape `\\`, `;`, `,`, `:` and `"` with a backslash) |
            | E-mail | `mailto:info@example.com?subject=Hello&body=Text` (URL encoded) |
            | Phone | `tel:+498912345` |
            | SMS | `SMSTO:+491701234:Text` |
            | Location | `geo:48.137154,11.576124` |
            | Contact | vCard 3.0 (`BEGIN:VCARD` … `END:VCARD`, lines separated by `\\n`) |
            | Event | iCalendar `BEGIN:VEVENT` … `END:VEVENT` |
            | EPC QR code (Girocode) | see below |

            ### EPC QR code (Girocode) for bank transfers

            Lines separated by `\\n`, `errorLevel` **must** be `MEDIUM`:

            ```
            BCD                       service tag
            002                       version (002: BIC is optional within the EEA)
            1                         character set (1 = UTF-8)
            SCT                       SEPA credit transfer
            <BIC>                     optional, may be empty
            <name of beneficiary>     max. 70 characters
            <IBAN>                    without spaces
            EUR<amount>               e.g. EUR123.45, optional
            <purpose code>            usually empty
            <structured reference>    usually empty (use either this or the text)
            <remittance text>         max. 140 characters
            ```

            Example request body:

            ```json
            {
              "data": "BCD\\n002\\n1\\nSCT\\n\\nFewo Muster GmbH\\nDE89370400440532013000\\nEUR450.00\\n\\n\\nRechnung 2026-0042",
              "errorLevel": "MEDIUM",
              "imageSize": 300
            }
            ```

            ## Machine readable specification

            * OpenAPI JSON: `/v3/api-docs`
            * OpenAPI YAML: `/v3/api-docs.yaml`
            """;

    @Bean
    OpenAPI openApi(@Value("${security.basic-auth.username:}") String username,
                    @Value("${security.basic-auth.password:}") String password)
    {
        OpenAPI openApi = new OpenAPI()
                .info(new Info()
                        .title("QR Code Server API")
                        .version("1.0")
                        .description(DESCRIPTION))
                .components(new Components()
                        .addSecuritySchemes(BASIC_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")
                                .description("Only required if credentials are configured on the server")));

        if (StringUtils.hasText(username) && StringUtils.hasText(password))
        {
            openApi.addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
        }

        return openApi;
    }
}
