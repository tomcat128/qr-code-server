# QR code server

A small REST service that creates QR codes as PNG images, based on Java 25, Spring Boot and the
[ZXing](https://github.com/zxing/zxing) library.

- REST API: send JSON, get a PNG image back
- Web frontend to create QR codes in the browser: URL, text, WiFi, contact (vCard), e-mail, phone,
  SMS, location, calendar event and EPC QR code (Girocode)
- OpenAPI documentation with Swagger UI
- Optional HTTP Basic Auth

Docker image: [fehrenbacher/qrcode-server](https://hub.docker.com/r/fehrenbacher/qrcode-server)

## Quick start

```shell
docker run -d --name qrcode-server -p 8080:8080 fehrenbacher/qrcode-server:1.2
```

Then open http://localhost:8080/ in your browser.

## Endpoints

| Endpoint | Description |
|---|---|
| `POST /` | Creates a QR code, returns `image/png` |
| `GET /create` | Web frontend (`GET /` redirects here) |
| `GET /docs` | API documentation (Swagger UI) |
| `GET /v3/api-docs` | OpenAPI specification as JSON (`/v3/api-docs.yaml` for YAML), e.g. to generate clients |
| `GET /hello` | Health check, returns a short text |

The web frontend shows a preview and a download of the generated PNG, and below the form the request
sent to the backend including an equivalent cURL command.

## Building from source

Requirements: Java 25 and Maven 3.9.

```shell
mvn clean package
java -jar target/qr-server.jar
```

The server starts on port 8080. Lombok is configured as annotation processor in the `pom.xml`, which is
required since JDK 23.

## Configuration

Configuration is read from `src/main/resources/application.properties`. Every property can be
overridden with an environment variable, a system property (`-D...`) or an external
`config/application.properties` next to the JAR.

| Property | Environment variable | Default | Description |
|---|---|---|---|
| `server.port` | `SERVER_PORT` | `8080` | HTTP port |
| `security.basic-auth.username` | `SECURITY_BASICAUTH_USERNAME` | `admin` | User name for HTTP Basic Auth |
| `security.basic-auth.password` | `SECURITY_BASICAUTH_PASSWORD` | *(empty)* | Password for HTTP Basic Auth. **If empty, all endpoints are open.** |
| `qr.image-path.codes` | `QR_IMAGEPATH_CODES` | *(empty)* | If set, every created image is also saved to this directory |

If a password is set, **every** endpoint requires Basic Auth, including the frontend, the
documentation and `/hello`.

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

Leave out `-u` if no Basic Auth is configured. More requests for the IntelliJ HTTP client are in
[`http-requests/examples.http`](http-requests/examples.http).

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
  "data": "BCD\n002\n1\nSCT\nBFSWDE33BER\nWikimedia Foerdergesellschaft\nDE33100205000001194700\nEUR123.45\n\n\nSpende fuer Wikipedia",
  "errorLevel": "MEDIUM",
  "imageSize": 300
}
```

Lines: service tag `BCD`, version `002`, character set `1` (UTF-8), `SCT`, BIC (optional), name of
the beneficiary (max. 70 characters), IBAN, amount (`EUR` + amount, optional), purpose code,
structured reference, remittance text (max. 140 characters).
More about the format: https://en.wikipedia.org/wiki/EPC_QR_code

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

The complete API description is available in the running application at `/docs`.

## Docker

### Building the image

The image copies the JAR from the `target` folder, so build it first:

```shell
mvn clean package
docker build -t qrcode-server .
docker run -d --name qrcode-server -p 8080:8080 qrcode-server
```

### Custom configuration

Use environment variables:

```shell
docker run -d -p 8080:8080 \
  -e SECURITY_BASICAUTH_USERNAME=someuser \
  -e SECURITY_BASICAUTH_PASSWORD=changeit \
  fehrenbacher/qrcode-server:1.2
```

Or mount a directory with an `application.properties`. The JAR lives in `/srv` inside the container,
so a `config` directory next to it is picked up automatically:

```shell
docker run -d -p 8080:8080 -v "$PWD/config":/srv/config:ro fehrenbacher/qrcode-server:1.2
```

### Docker Compose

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

Put the password into a `.env` file next to the compose file (`QR_PASSWORD=change-me`).
`${QR_PASSWORD:?...}` makes `docker compose up` fail if no password is set, so the server never runs
unprotected by accident.

Other services in the same compose project reach the server at `http://qrcode-server:8080/`, no port
mapping needed. Use `depends_on` with `condition: service_healthy` to wait until it is ready.

### Docker Hub description

The description on Docker Hub is maintained in [`DOCKERHUB.md`](DOCKERHUB.md).
