# Secure Transaction API 🔐☕

**English** | [Português (BR)](README.pt-BR.md)

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Security](https://img.shields.io/badge/AppSec-by%20design-red?style=for-the-badge)
[![CI](https://github.com/LuizGrochevski/secure-transaction-api/actions/workflows/ci.yml/badge.svg)](https://github.com/LuizGrochevski/secure-transaction-api/actions/workflows/ci.yml)
![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)

A PIX-style money transfer REST API built with **Spring Boot 3** and **Java 21**, with **security applied by design** — it is not an external AppSec tool, it is an API that *is* secure.

It grew out of real-world experience integrating payment and PIX APIs (TxFuel). The goal is to demonstrate challenge-before-execute MFA, IDOR protection, an append-only audit log and short-lived JWT access tokens, all inside a backend domain I already know well.

It complements **[vehicle-telemetry-api](https://github.com/LuizGrochevski/vehicle-telemetry-api)** (Quarkus) by showing the same level of rigor in Spring Boot.

> PIX is Brazil's instant payment system; transfers are addressed to a "PIX key" (email, phone, random key, etc.).

---

## 🎓 Projeto Integrador II

Coursework documentation (in Portuguese):

| Folder | Contents |
|---|---|
| [docs/situacao-1](docs/situacao-1) | Planning: [scope](docs/situacao-1/escopo.md), [use cases](docs/situacao-1/casos-de-uso.md), [UML diagrams](docs/situacao-1/diagramas), [UI](docs/situacao-1/ihc-telas.md), data model, [schema.sql](docs/situacao-1/schema.sql) and [data dictionary](docs/situacao-1/dicionario-de-dados.md) |
| [docs/situacao-2](docs/situacao-2) | Development: [MVC architecture](docs/situacao-2/arquitetura-mvc.md), [user manual](docs/situacao-2/manual-de-uso.md), [how to run](docs/situacao-2/como-rodar.md), [automated tests and known limitations](docs/situacao-2/testes-automatizados.md) |
| [docs/situacao-3](docs/situacao-3) | Validation: [test plan](docs/situacao-3/plano-de-testes.md), [tester form](docs/situacao-3/formulario-testadores.md), [reviews](docs/situacao-3/avaliacoes), [fixes](docs/situacao-3/correcoes-aplicadas.md), [video](docs/situacao-3/video.md) |

- **Live deployment:** https://secure-transaction-api.onrender.com (free tier: the first request may take about a minute)
- Vídeo: https://youtu.be/NhrSL6uHomQ
- **User test reports (in Portuguese):** [PDF](docs/situacao-3/avaliacoes/Laudos-de-Teste-PIT-II.pdf)

---

## ⚡ Quick start

```bash
git clone https://github.com/LuizGrochevski/secure-transaction-api.git
cd secure-transaction-api
mvn spring-boot:run   # API at http://localhost:8080
```

---

## 🚀 Features

- 🔐 JWT authentication (15-min access token). A 7-day refresh token is also issued and is rejected as an access token; there is no renewal endpoint yet
- 📱 Mandatory MFA/TOTP for transfers ≥ R$ 500 — **challenge before execution** (HTTP 202 + `challengeId`)
- 🛡️ IDOR protection (ownership checks on every query and on MFA confirmation)
- 📝 Append-only audit log for login, register, transfers and MFA failures
- 🔒 BCrypt cost 12 + Bean Validation
- 💰 Accounts with an initial balance, a unique PIX key and internal transfers
- 📲 MFA enrollment flow: `/mfa/setup` returns the TOTP secret + `otpauth://` URI, `/mfa/enable` activates it after a valid code
- ⚠️ Standardized JSON error responses (`{ status, message, timestamp }`), with no stack traces leaked
- 🖥️ Plain HTML/CSS/JavaScript front-end served by the API itself: sign-up, login, MFA activation with QR code, balance, transfers and statement
- 🧪 **59 automated tests** covering auth, validation, the MFA flow, IDOR, error handling, the production profile and the front-end
- 🗄️ In-memory H2 (dev) / PostgreSQL in production (`prod` profile, all secrets from environment variables)
- 🐳 Multi-stage Dockerfile running as a non-root user

---

## 🧠 Security architecture

```
POST /transfers (amount ≥ R$500)
        │
        ▼
   202 ACCEPTED + challengeId
   (status = PENDING_MFA — money has NOT left yet)
        │
        ▼
POST /transfers/confirm-mfa + TOTP
        │  ownership check (only the challenge owner)
        │  verifies TOTP
        ▼
   Debit source / credit destination
   status = COMPLETED
   AuditLog recorded
```

Transfers below the threshold execute immediately (200 COMPLETED).  
No large transfer completes without the second factor.

---

## 🛠️ Tech stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.3 |
| Security | Spring Security + JJWT + TOTP (samstevens) |
| Persistence | Spring Data JPA + H2 / PostgreSQL |
| Validation | Bean Validation |
| Tests | JUnit 5 + MockMvc |
| Language | Java 21 |

---

## ⚙️ Installation

### Prerequisites
- Java 21+
- Maven 3.9+

### Setup

```bash
git clone https://github.com/LuizGrochevski/secure-transaction-api.git
cd secure-transaction-api
mvn spring-boot:run
```

The API starts at `http://localhost:8080`, and the front-end is served at the same address (open it in the browser).

To use another port:
```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

### Production (Docker + PostgreSQL)

The `prod` profile reads every sensitive value from environment variables and refuses to start if a required one is missing.

```bash
docker build -t secure-transaction-api .
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://<host>:5432/<db> \
  -e DB_USER=<user> -e DB_PASSWORD=<password> \
  -e JWT_SECRET=<at least 32 bytes> \
  secure-transaction-api
```

---

## 📡 Endpoints

### Auth
| Method | Route | Auth | Description |
|---|---|---|---|
| POST | `/auth/register` | — | Creates a user + an account with R$ 1,000 |
| POST | `/auth/login` | — | Returns access + refresh tokens |

### Account
| Method | Route | Auth | Description |
|---|---|---|---|
| GET | `/accounts/me` | JWT | Returns the authenticated user's own account |

### MFA
| Method | Route | Auth | Description |
|---|---|---|---|
| POST | `/mfa/setup` | JWT | Generates the TOTP secret and `otpauth://` URI |
| POST | `/mfa/enable` | JWT | Activates MFA after a valid 6-digit code |

### Transfers
| Method | Route | Auth | Description |
|---|---|---|---|
| POST | `/transfers` | JWT | Starts a transfer (202 if MFA is required) |
| POST | `/transfers/confirm-mfa` | JWT | Confirms the TOTP and executes |
| GET | `/transfers` | JWT | Lists only the authenticated user's transfers |

---

## 💡 Usage example

```bash
# Register
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"luiz@test.com","password":"SenhaForte123!"}'

# Login
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"luiz@test.com","password":"SenhaForte123!"}'

# Small transfer (no MFA)
curl -X POST http://localhost:8080/transfers \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"toPixKey":"<destination-pix-key>","amount":10.50}'
# Response (HTTP 200):
# {"id":3,"status":"COMPLETED","challengeId":null,"amount":10.50}

# Enable MFA (required for transfers ≥ R$ 500; without it the API returns 409)
curl -X POST http://localhost:8080/mfa/setup \
  -H "Authorization: Bearer <token>"
# Response (HTTP 200): {"secret":"<base32-secret>","otpauthUri":"otpauth://totp/...&issuer=SecureTx&algorithm=SHA1&digits=6&period=30"}

curl -X POST http://localhost:8080/mfa/enable \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"code":"<6-digit code from the authenticator app>"}'
# Response (HTTP 200):
# {"mfaEnabled":true}

# Transfer ≥ R$500 → 202 + challengeId
curl -X POST http://localhost:8080/transfers \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"toPixKey":"<destination-pix-key>","amount":600.00}'
# Response (HTTP 202 Accepted) — nothing is debited until the code is confirmed:
# {"id":2,"status":"PENDING_MFA","challengeId":"3104871c-1cf3-469d-aa42-89f4da68e2fc","amount":600.00}

# Confirm MFA
curl -X POST http://localhost:8080/transfers/confirm-mfa \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"challengeId":"<uuid>","code":"123456"}'
# Response (HTTP 200):
# {"id":2,"status":"COMPLETED","challengeId":null,"amount":600.00}
```

#### Error responses (standard format `{ status, message, timestamp }`, messages in Portuguese)

```bash
# Another user tries to confirm someone else's challengeId (IDOR) (HTTP 403)
{"status":403,"message":"Esta transferência não pertence ao usuário autenticado","timestamp":"2026-12-05T01:09:07.380421341Z"}

# Transfer ≥ R$ 500 without MFA enabled (HTTP 409)
{"status":409,"message":"Ative o MFA para transferências a partir de R$ 500,00","timestamp":"2026-12-05T01:09:13.896065819Z"}

# Request without a token (HTTP 401)
{"status":401,"message":"Autenticação necessária: envie um token válido no cabeçalho Authorization","timestamp":"2026-12-05T01:09:07.467631317Z"}
```

> The responses above were captured from a real local run (H2 profile) on 2026-12-05; ids, PIX keys and timestamps will differ on each run.

---

## 🧪 Tests

```bash
mvn test
```

```
AuthIntegrationTest      6 tests  — register, login, password validation, refresh token rejected
AccountControllerTest    2 tests  — own account data, no token
MfaIntegrationTest       4 tests  — MFA setup/enable, 409 without MFA
AuditPersistenceTest     4 tests  — failure audit persisted, FAILED transfer
TransferSecurityTest     8 tests  — MFA 202, IDOR, balance, self-transfer, statement
PendingTransferTest      2 tests  — pending transfer credits nothing, duplicate rejected
ValidationTest           3 tests  — invalid email, zero/negative amount
ErrorHandlingTest        7 tests  — standard error format
StaticFrontendTest      14 tests  — static front-end served, API protected
ProdProfileConfigTest    2 tests  — prod profile without secrets
JwtServiceTest           4 tests  — generate, validate, different secret, token type
MfaServiceTest           3 tests  — secret, verify null, wrong code
─────────────────────────────────────
Total: 59 passed
```

---

## 📁 Structure

```
secure-transaction-api/
├── src/main/java/com/grochevski/securetx/
│   ├── config/          # SecurityConfig + GlobalExceptionHandler
│   ├── controller/      # Auth, Account, Mfa, Transfer
│   ├── domain/          # User, Account, Transfer, AuditLog
│   ├── dto/             # Request/Response records + ApiError
│   ├── exception/       # Typed exceptions mapped to HTTP status
│   ├── repository/      # JPA repositories
│   ├── security/        # JwtService + JwtAuthFilter + JSON 401/403 handler
│   └── service/         # Auth, Account, Transfer, Mfa, MfaEnrollment, Audit
├── src/main/resources/
│   ├── static/          # HTML/CSS/JS front-end
│   └── application-prod.yml
├── src/test/java/       # 59 security and integration tests
├── docs/                # Projeto Integrador II documentation
├── Dockerfile
└── pom.xml
```

---

## 👨‍💻 Author

**Luiz Felipe Grochevski** — [LinkedIn](https://www.linkedin.com/in/luiz-felipe-grochevski) | [GitHub](https://github.com/LuizGrochevski)

---

## ⚠️ Disclaimer

Educational project. Do not use in production without additional security review (real rate limiting, secrets management, TLS, etc.).

## License

[MIT](LICENSE)
