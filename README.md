# DocGen SaaS — Enterprise Document Generation Engine

A multi-tenant, API-first document generation platform built with Java 21 + Spring Boot 3.

---

## Prerequisites

Make sure you have these installed:

| Tool | Version | Install |
|------|---------|---------|
| Java | 21+ | https://adoptium.net |
| Maven | 3.9+ | https://maven.apache.org |
| Docker + Docker Compose | latest | https://docker.com |
| LibreOffice | 7+ | `sudo apt install libreoffice` (Linux) / https://libreoffice.org (Mac/Win) |

---

## Step 1 — Start Infrastructure

```bash
docker compose up -d
```

This starts:
- **PostgreSQL** on port 5432 (database: docgen, user: docgen, pass: docgen123)
- **Redis** on port 6379
- **LocalStack** (fake S3) on port 4566

Wait ~15 seconds for LocalStack to initialize the S3 bucket.

---

## Step 2 — Install Playwright Chromium (first time only)

```bash
mvn compile exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

This downloads the headless Chromium binary (~150MB). Only needed once.

---

## Step 3 — Run the Application

```bash
mvn spring-boot:run
```

The app starts on **http://localhost:8080**

You'll see Flyway run the migration and create the `tenants` + `templates` tables with a seeded test tenant.

---

## Step 4 — Test the API

A test tenant is auto-seeded by Flyway with API key: `test-api-key-local-dev-12345`

### 4a. Get a JWT Token

```bash
curl -X POST http://localhost:8080/v1/auth/token \
  -H "X-Api-Key: test-api-key-local-dev-12345"
```

**Response:**
```json
{
  "token": "eyJhbGci...",
  "tenantId": "00000000-0000-0000-0000-000000000001",
  "tenantName": "Test Tenant"
}
```

Save the token:
```bash
TOKEN="eyJhbGci..."
```

### 4b. Upload an HTML Template

```bash
curl -X POST http://localhost:8080/v1/templates \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@samples/invoice-template.html" \
  -F "name=Invoice Template" \
  -F 'samplePayload={"customer_name":"Acme"}'
```

**Response:**
```json
{
  "templateId": "abc123...",
  "name": "Invoice Template",
  "engineType": "HTML",
  "createdAt": "2026-06-04T10:00:00"
}
```

Save the template ID:
```bash
TEMPLATE_ID="abc123..."
```

### 4c. Generate a PDF

```bash
curl -X POST http://localhost:8080/v1/templates/$TEMPLATE_ID/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"payload\": $(cat samples/invoice-payload.json | tr -d '\n' | python3 -c 'import json,sys; print(json.dumps(sys.stdin.read()))')}" \
  --output output-invoice.pdf

open output-invoice.pdf   # macOS
xdg-open output-invoice.pdf  # Linux
```

### 4d. List Templates

```bash
curl http://localhost:8080/v1/templates \
  -H "Authorization: Bearer $TOKEN"
```

### 4e. Delete a Template

```bash
curl -X DELETE http://localhost:8080/v1/templates/$TEMPLATE_ID \
  -H "Authorization: Bearer $TOKEN"
```

---

## API Reference

### Auth
| Method | Endpoint | Header | Description |
|--------|----------|--------|-------------|
| POST | `/v1/auth/token` | `X-Api-Key: <key>` | Get JWT token |

### Templates
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/v1/templates` | Upload template (multipart) |
| GET | `/v1/templates` | List tenant's templates |
| DELETE | `/v1/templates/{id}` | Delete template |

### Generation
| Method | Endpoint | Body | Description |
|--------|----------|------|-------------|
| POST | `/v1/templates/{id}/generate` | `{"payload": "{}"}` | Generate PDF |

All endpoints (except `/v1/auth/token`) require: `Authorization: Bearer <JWT>`

---

## Template Syntax

### HTML Templates (Handlebars)
```html
<p>Hello {{customer_name}}</p>

{{#each line_items}}
  <div>{{this.description}} - {{this.amount}}</div>
{{/each}}

{{#if is_paid}}
  <span>PAID</span>
{{/if}}
```

### DOCX Templates
Use `{{placeholder}}` syntax directly in your Word document text:
```
Dear {{customer_name}},

Your invoice {{invoice_number}} for {{total_amount}} is due on {{due_date}}.
```

---

## Project Structure

```
src/main/java/com/docgen/
├── DocGenApplication.java          # Entry point
├── config/                         # Security, Redis, S3 config
├── controller/                     # REST controllers (Auth, Template, Generation)
├── domain/                         # JPA entities (Tenant, Template)
├── dto/                            # Request/response objects
├── exception/                      # Exception handling
├── repository/                     # Spring Data JPA repos
├── security/                       # JWT provider + filter
└── service/
    ├── engine/
    │   ├── HtmlPdfEngine.java      # Playwright headless Chromium
    │   └── DocxPdfEngine.java      # LibreOffice CLI
    ├── validator/
    │   ├── HtmlTemplateValidator.java
    │   └── DocxTemplateValidator.java
    ├── GenerationService.java
    ├── StorageService.java
    └── TemplateService.java
```

---

## Troubleshooting

**Port already in use:**
```bash
lsof -i :5432   # check postgres
lsof -i :6379   # check redis
```

**Playwright Chromium not found:**
```bash
mvn compile exec:java -e -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
```

**LibreOffice not found (DOCX→PDF):**
- Ubuntu/Debian: `sudo apt install libreoffice`
- macOS: `brew install --cask libreoffice`
- Windows: Download from https://libreoffice.org

**LocalStack S3 bucket not created:**
```bash
docker exec docgen-localstack awslocal s3 mb s3://docgen-local
```

**Flyway migration failed:**
```bash
# Reset DB
docker exec -it docgen-postgres psql -U docgen -c "DROP SCHEMA public CASCADE; CREATE SCHEMA public;"
# Restart app
mvn spring-boot:run
```

---

## Next Steps (not yet implemented)

- [ ] Redis binary cache for hot templates
- [ ] Async generation queue (Redis Streams)
- [ ] Rate limiting middleware
- [ ] Tenant management admin API
- [ ] Multi-page table overflow handling (AC-1)
- [ ] Prometheus metrics endpoint
