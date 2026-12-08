# Secure Transaction API 🔐☕

[English](README.md) | **Português (BR)**

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Security](https://img.shields.io/badge/AppSec-by%20design-red?style=for-the-badge)
[![CI](https://github.com/LuizGrochevski/secure-transaction-api/actions/workflows/ci.yml/badge.svg)](https://github.com/LuizGrochevski/secure-transaction-api/actions/workflows/ci.yml)
![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)

API REST de transferências no estilo PIX, construída com **Spring Boot 3** e **Java 21**, com **segurança aplicada por design** — não é uma ferramenta de AppSec externa, é uma API que *é* segura.

Nasceu da experiência real com integração de APIs de pagamento e PIX (TxFuel). O objetivo é demonstrar MFA challenge-before-execute, proteção contra IDOR, audit log append-only e tokens JWT de acesso de curta duração, tudo dentro de um domínio de backend que eu já domino.

Complementa o **[vehicle-telemetry-api](https://github.com/LuizGrochevski/vehicle-telemetry-api)** (Quarkus) mostrando o mesmo nível de rigor em Spring Boot.

---

## 🎓 Projeto Integrador II

| Pasta | Conteúdo |
|---|---|
| [docs/situacao-1](docs/situacao-1) | Planejamento: [escopo](docs/situacao-1/escopo.md), [casos de uso](docs/situacao-1/casos-de-uso.md), [diagramas UML](docs/situacao-1/diagramas), [telas (IHC)](docs/situacao-1/ihc-telas.md), modelos de dados, [schema.sql](docs/situacao-1/schema.sql) e [dicionário de dados](docs/situacao-1/dicionario-de-dados.md) |
| [docs/situacao-2](docs/situacao-2) | Desenvolvimento: [arquitetura MVC](docs/situacao-2/arquitetura-mvc.md), [manual de uso](docs/situacao-2/manual-de-uso.md), [como rodar](docs/situacao-2/como-rodar.md), [testes automatizados e limitações conhecidas](docs/situacao-2/testes-automatizados.md) |
| [docs/situacao-3](docs/situacao-3) | Validação: [plano de testes](docs/situacao-3/plano-de-testes.md), [formulário dos testadores](docs/situacao-3/formulario-testadores.md), [avaliações](docs/situacao-3/avaliacoes), [correções](docs/situacao-3/correcoes-aplicadas.md), [vídeo](docs/situacao-3/video.md) |

- **Aplicação publicada:** https://secure-transaction-api.onrender.com (plano gratuito: o primeiro acesso pode levar cerca de 1 minuto)
- Vídeo: https://youtu.be/NhrSL6uHomQ
- **Laudos de teste dos usuários:** [PDF](docs/situacao-3/avaliacoes/Laudos-de-Teste-PIT-II.pdf)

---

## ⚡ Início rápido

```bash
git clone https://github.com/LuizGrochevski/secure-transaction-api.git
cd secure-transaction-api
mvn spring-boot:run   # API em http://localhost:8080
```

---

## 🚀 Funcionalidades

- 🔐 Autenticação JWT (access token de 15 min). Um refresh token de 7 dias também é emitido e é recusado como token de acesso; ainda não há endpoint de renovação
- 📱 MFA/TOTP obrigatório para transferências ≥ R$ 500 — **challenge antes da execução** (HTTP 202 + `challengeId`)
- 🛡️ Proteção contra IDOR (ownership checks em toda query e confirmação de MFA)
- 📝 Audit log append-only de login, register, transferências e falhas de MFA
- 🔒 BCrypt cost 12 + Bean Validation
- 💰 Contas com saldo inicial, chave PIX única e transferências internas
- 📲 Fluxo de cadastro do MFA: `/mfa/setup` devolve o secret TOTP + URI `otpauth://`, `/mfa/enable` ativa após um código válido
- ⚠️ Respostas de erro padronizadas em JSON (`{ status, message, timestamp }`), sem vazar stack trace
- 🖥️ Front-end em HTML/CSS/JavaScript puro servido pela própria API: cadastro, login, ativação do MFA com QR code, saldo, transferências e extrato
- 🧪 **59 testes automatizados** cobrindo auth, validação, fluxo de MFA, IDOR, tratamento de erros, perfil de produção e front-end
- 🗄️ H2 em memória (dev) / PostgreSQL em produção (perfil `prod`, todos os segredos via variáveis de ambiente)
- 🐳 Dockerfile multi-stage rodando com usuário sem privilégios

---

## 🧠 Arquitetura de segurança

```
POST /transfers (valor ≥ R$500)
        │
        ▼
   202 ACCEPTED + challengeId
   (status = PENDING_MFA — dinheiro AINDA NÃO saiu)
        │
        ▼
POST /transfers/confirm-mfa + TOTP
        │  ownership check (só o dono do challenge)
        │  verifica TOTP
        ▼
   Debita origem / credita destino
   status = COMPLETED
   AuditLog registrado
```

Transferências abaixo do threshold executam na hora (200 COMPLETED).  
Nenhuma transferência grande completa sem a segunda fator.

---

## 🛠️ Tecnologias

| Camada | Tecnologia |
|---|---|
| Framework | Spring Boot 3.3 |
| Segurança | Spring Security + JJWT + TOTP (samstevens) |
| Persistência | Spring Data JPA + H2 / PostgreSQL |
| Validação | Bean Validation |
| Testes | JUnit 5 + MockMvc |
| Linguagem | Java 21 |

---

## ⚙️ Instalação

### Pré-requisitos
- Java 21+
- Maven 3.9+

### Setup

```bash
git clone https://github.com/LuizGrochevski/secure-transaction-api.git
cd secure-transaction-api
mvn spring-boot:run
```

A API sobe em `http://localhost:8080`, e o front-end fica no mesmo endereço (abra no navegador).

Para outra porta:
```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

### Produção (Docker + PostgreSQL)

O perfil `prod` lê todos os valores sensíveis de variáveis de ambiente e não sobe se faltar alguma obrigatória.

```bash
docker build -t secure-transaction-api .
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:postgresql://<host>:5432/<banco> \
  -e DB_USER=<usuario> -e DB_PASSWORD=<senha> \
  -e JWT_SECRET=<no mínimo 32 bytes> \
  secure-transaction-api
```

---

## 📡 Endpoints

### Auth
| Método | Rota | Auth | Descrição |
|---|---|---|---|
| POST | `/auth/register` | — | Cria usuário + conta com R$ 1.000 |
| POST | `/auth/login` | — | Retorna access + refresh token |

### Conta
| Método | Rota | Auth | Descrição |
|---|---|---|---|
| GET | `/accounts/me` | JWT | Retorna a conta do próprio usuário autenticado |

### MFA
| Método | Rota | Auth | Descrição |
|---|---|---|---|
| POST | `/mfa/setup` | JWT | Gera o secret TOTP e a URI `otpauth://` |
| POST | `/mfa/enable` | JWT | Ativa o MFA após um código de 6 dígitos válido |

### Transfers
| Método | Rota | Auth | Descrição |
|---|---|---|---|
| POST | `/transfers` | JWT | Inicia transferência (202 se MFA necessário) |
| POST | `/transfers/confirm-mfa` | JWT | Confirma TOTP e executa |
| GET | `/transfers` | JWT | Lista apenas as do usuário autenticado |

---

## 💡 Exemplo de uso

```bash
# Registrar
curl -X POST http://localhost:8080/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"luiz@test.com","password":"SenhaForte123!"}'

# Login
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"luiz@test.com","password":"SenhaForte123!"}'

# Transferência pequena (sem MFA)
curl -X POST http://localhost:8080/transfers \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"toPixKey":"<pix-do-destino>","amount":10.50}'
# Resposta (HTTP 200):
# {"id":3,"status":"COMPLETED","challengeId":null,"amount":10.50}

# Ativar o MFA (obrigatório para transferências ≥ R$ 500; sem ele a API responde 409)
curl -X POST http://localhost:8080/mfa/setup \
  -H "Authorization: Bearer <token>"
# Resposta (HTTP 200): {"secret":"<segredo-base32>","otpauthUri":"otpauth://totp/...&issuer=SecureTx&algorithm=SHA1&digits=6&period=30"}

curl -X POST http://localhost:8080/mfa/enable \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"code":"<código de 6 dígitos do app autenticador>"}'
# Resposta (HTTP 200):
# {"mfaEnabled":true}

# Transferência ≥ R$500 → 202 + challengeId
curl -X POST http://localhost:8080/transfers \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"toPixKey":"<pix-do-destino>","amount":600.00}'
# Resposta (HTTP 202 Accepted) — nada é debitado até a confirmação do código:
# {"id":2,"status":"PENDING_MFA","challengeId":"3104871c-1cf3-469d-aa42-89f4da68e2fc","amount":600.00}

# Confirmar MFA
curl -X POST http://localhost:8080/transfers/confirm-mfa \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"challengeId":"<uuid>","code":"123456"}'
# Resposta (HTTP 200):
# {"id":2,"status":"COMPLETED","challengeId":null,"amount":600.00}
```

#### Respostas de erro (formato padrão `{ status, message, timestamp }`)

```bash
# Outro usuário tenta confirmar o challengeId de alguém (IDOR) (HTTP 403)
{"status":403,"message":"Esta transferência não pertence ao usuário autenticado","timestamp":"2026-12-05T01:09:07.380421341Z"}

# Transferência ≥ R$ 500 sem MFA ativado (HTTP 409)
{"status":409,"message":"Ative o MFA para transferências a partir de R$ 500,00","timestamp":"2026-12-05T01:09:13.896065819Z"}

# Requisição sem token (HTTP 401)
{"status":401,"message":"Autenticação necessária: envie um token válido no cabeçalho Authorization","timestamp":"2026-12-05T01:09:07.467631317Z"}
```

> As respostas acima foram capturadas de uma execução local real (perfil H2) em 05/12/2026; ids, chaves PIX e timestamps mudam a cada execução.

---

## 🧪 Testes

```bash
mvn test
```

```
AuthIntegrationTest      6 testes  — register, login, validação de senha, refresh token recusado
AccountControllerTest    2 testes  — dados da própria conta, sem token
MfaIntegrationTest       4 testes  — setup/enable do MFA, 409 sem MFA
AuditPersistenceTest     4 testes  — auditoria de falhas gravada, transferência FAILED
TransferSecurityTest     8 testes  — MFA 202, IDOR, saldo, self-transfer, extrato
PendingTransferTest      2 tests  — pendente sem crédito, envio duplicado recusado
ValidationTest           3 testes  — email inválido, amount zero/negativo
ErrorHandlingTest        7 testes  — formato padrão de erro
StaticFrontendTest      14 testes  — front-end estático servido, API protegida
ProdProfileConfigTest    2 testes  — perfil de produção sem segredos
JwtServiceTest           4 testes  — generate, validate, secret diferente, tipo do token
MfaServiceTest           3 testes  — secret, verify null, código errado
─────────────────────────────────────
Total: 59 passed
```

---

## 📁 Estrutura

```
secure-transaction-api/
├── src/main/java/com/grochevski/securetx/
│   ├── config/          # SecurityConfig + GlobalExceptionHandler
│   ├── controller/      # Auth, Account, Mfa, Transfer
│   ├── domain/          # User, Account, Transfer, AuditLog
│   ├── dto/             # Request/Response records + ApiError
│   ├── exception/       # Exceções tipadas mapeadas para status HTTP
│   ├── repository/      # JPA repositories
│   ├── security/        # JwtService + JwtAuthFilter + handler JSON de 401/403
│   └── service/         # Auth, Account, Transfer, Mfa, MfaEnrollment, Audit
├── src/main/resources/
│   ├── static/          # Front-end HTML/CSS/JS
│   └── application-prod.yml
├── src/test/java/       # 59 testes de segurança e integração
├── docs/                # documentação do Projeto Integrador II
├── Dockerfile
└── pom.xml
```

---

## 👨‍💻 Autor

**Luiz Felipe Grochevski** — [LinkedIn](https://www.linkedin.com/in/luiz-felipe-grochevski) | [GitHub](https://github.com/LuizGrochevski)

---

## ⚠️ Aviso

Projeto educacional. Não usar em produção sem revisão de segurança adicional (rate limiting real, secrets management, TLS, etc.).

