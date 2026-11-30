# QR Code Server

A small REST service that creates QR codes as PNG images. Based on Java 25, Spring Boot and the
[ZXing](https://github.com/zxing/zxing) library.

- REST API: send JSON, get a PNG image back
- Web frontend to create QR codes in the browser (URL, text, WiFi, contact, e-mail, phone, SMS,
  location, calendar event, EPC QR code / Girocode)
- OpenAPI documentation with Swagger UI
- Optional HTTP Basic Auth

Source code and Dockerfile: https://github.com/tomcat128/qr-code-server

## Tags

| Tag | Description |
|---|---|
| `latest`, `1.2` | Java 25, Spring Boot 4.2, web frontend, OpenAPI documentation, UTF-8 support |
| `1.1` | Java 21, Spring Boot 3.5 |
| `1.0` | Java 17 |

Pin a version tag like `1.2` in production instead of `latest`.

## Quick start

```shell
docker run -d --name qrcode-server -p 8080:8080 fehrenbacher/qrcode-server:1.2
```

Then open http://localhost:8080/ in your browser.

| Endpoint | Description |
|---|---|
| `POST /` | Creates a QR code, returns `image/png` |
| `GET /create` | Web frontend (`GET /` redirects here) |
| `GET /docs` | API documentation (Swagger UI) |
| `GET /v3/api-docs` | OpenAPI specification as JSON (`/v3/api-docs.yaml` for YAML), e.g. to generate clients |
| `GET /hello` | Health check, returns a short text |

## Configuration

The container is configured with environment variables:

| Variable | Default | Description |
|---|---|---|
| `SECURITY_BASICAUTH_USERNAME` | `admin` | User name for HTTP Basic Auth |
| `SECURITY_BASICAUTH_PASSWORD` | *(empty)* | Password for HTTP Basic Auth. **If empty, all endpoints are open.** |
| `QR_IMAGEPATH_CODES` | *(empty)* | If set, every created image is also saved to this directory |
| `SERVER_PORT` | `8080` | Port inside the container |

If a password is set, **every** endpoint requires Basic Auth, including the frontend, the
documentation and `/hello`.

Alternatively mount your own `application.properties` to `/srv/config`:

```shell
docker run -d -p 8080:8080 -v "$PWD/config":/srv/config:ro fehrenbacher/qrcode-server:1.2
```

## Docker Compose

```yaml
services:
  qrcode-server:
    image: fehrenbacher/qrcode-server:1.2
    container_name: qrcode-server
    restart: unless-stopped
    environment:
      SECURITY_BASICAUTH_USERNAME: ${QR_USER:-qr-client}
      SECURITY_BASICAUTH_PASSWORD: ${QR_PASSWORD:?QR_PASSWORD is missing}
    ports:
      - "8080:8080"   # only needed if the frontend or docs should be reachable from outside
    healthcheck:
      test: ["CMD-SHELL", "curl -fs -u \"$$SECURITY_BASICAUTH_USERNAME:$$SECURITY_BASICAUTH_PASSWORD\" http://localhost:8080/hello || exit 1"]
      interval: 30s
      timeout: 5s
      start_period: 20s
      retries: 3
```

Put the password into a `.env` file next to the compose file:

```
QR_PASSWORD=change-me
```

`${QR_PASSWORD:?...}` makes `docker compose up` fail if no password is set, so the server never runs
unprotected by accident.

### Using it from another service

Services in the same compose project reach the server by its service name, no port mapping needed:

```yaml
services:
  my-app:
    image: my-app:latest
    environment:
      QR_SERVER_URL: http://qrcode-server:8080/
      QR_SERVER_USER: ${QR_USER:-qr-client}
      QR_SERVER_PASSWORD: ${QR_PASSWORD}
    depends_on:
      qrcode-server:
        condition: service_healthy

  qrcode-server:
    # ... as above
```

## Using the API

Send a JSON request to `POST /`. The response body is the raw PNG image.

```shell
curl -X POST 'http://localhost:8080/' \
  -u 'qr-client:change-me' \
  -H 'Content-Type: application/json' \
  -H 'Accept: image/png, application/json' \
  -d '{"data": "https://www.example.com", "errorLevel": "MEDIUM", "imageSize": 300}' \
  -o qr-code.png
```

| Field | Description |
|---|---|
| `data` | Content of the QR code (UTF-8) |
| `errorLevel` | `LOW` (~7 %), `MEDIUM` (~15 %), `QUARTILE` (~25 %) or `HIGH` (~30 %) of the code may be damaged |
| `imageSize` | Width and height of the square image in pixels, 100 to 2000 recommended |

| Status | Meaning |
|---|---|
| `200` | Success, body is the PNG image (`image/png`) |
| `400` | Malformed JSON, missing field or invalid `errorLevel` (JSON error body) |
| `401` | Credentials missing or wrong, only if Basic Auth is configured (empty body) |

Send `Accept: image/png, application/json`. With only `image/png` the server cannot return the JSON
error details.

### Content formats

The server encodes `data` as it is. For a specific QR code type the client builds the content:

| Type | `data` |
|---|---|
| URL | `https://www.example.com` |
| WiFi | `WIFI:T:WPA;S:MyNetwork;P:MyPassword;;` (escape `\ ; , : "` with a backslash) |
| E-mail | `mailto:info@example.com?subject=Hello&body=Text` |
| Phone | `tel:+498912345` |
| SMS | `SMSTO:+491701234:Text` |
| Location | `geo:48.137154,11.576124` |
| Contact | vCard 3.0, `BEGIN:VCARD` … `END:VCARD` |
| Event | iCalendar, `BEGIN:VEVENT` … `END:VEVENT` |

### EPC QR code (Girocode) for SEPA transfers

Lines separated by `\n`, `errorLevel` must be `MEDIUM`:

```json
{
  "data": "BCD\n002\n1\nSCT\n\nJane Doe\nDE89370400440532013000\nEUR123.45\n\n\nInvoice 2026-0042",
  "errorLevel": "MEDIUM",
  "imageSize": 300
}
```

Lines: service tag `BCD`, version `002`, character set `1` (UTF-8), `SCT`, BIC (optional), name of
the beneficiary (max. 70 characters), IBAN, amount (`EUR` + amount, optional), purpose code,
structured reference, remittance text (max. 140 characters).

### Java (Spring `RestClient`)

```java
RestClient client = RestClient.builder()
        .baseUrl("http://qrcode-server:8080")
        .defaultHeaders(headers -> headers.setBasicAuth("qr-client", password))
        .build();

byte[] png = client.post()
        .uri("/")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.IMAGE_PNG, MediaType.APPLICATION_JSON)
        .body(Map.of("data", "https://www.example.com", "errorLevel", "MEDIUM", "imageSize", 300))
        .retrieve()
        .body(byte[].class);
```

The complete API description is available in the running container at `/docs`.
