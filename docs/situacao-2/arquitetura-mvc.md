# Arquitetura: padrão MVC

## Correspondência com o MVC

| Papel | Onde está no projeto |
|---|---|
| **Model** | Entidades (`domain`), regras de negócio (`service`) e acesso a dados (`repository`) |
| **View** | Páginas HTML, CSS e JavaScript em `src/main/resources/static`, que apresentam as respostas JSON |
| **Controller** | Classes em `controller`, que recebem as requisições HTTP, validam a entrada e acionam os serviços |

Como o back-end é uma API REST, não há renderização de páginas no servidor: a visão roda no navegador e conversa com os controladores por JSON.

```mermaid
flowchart LR
    subgraph view["View (navegador)"]
        html["HTML + CSS"]
        js["JavaScript<br/>api.js e scripts das telas"]
    end
    subgraph servidor["Aplicação Spring Boot"]
        filtro["Spring Security<br/>JwtAuthFilter"]
        ctrl["Controller"]
        svc["Service"]
        repo["Repository (JPA)"]
        dom["Domain"]
    end
    db[("PostgreSQL<br/>ou H2")]

    html --- js
    js -- "HTTP + JSON" --> filtro --> ctrl --> svc --> repo --> db
    svc --> dom
    repo --> dom
```

## Pacotes

| Pacote | Responsabilidade |
|---|---|
| `controller` | `AuthController`, `AccountController`, `MfaController`, `TransferController` |
| `service` | Regras de negócio: autenticação, conta, ativação e verificação de MFA, transferências e auditoria |
| `repository` | Interfaces Spring Data JPA |
| `domain` | Entidades `User`, `Account`, `Transfer`, `AuditLog` |
| `dto` | Objetos de entrada e saída; as entidades não são devolvidas pela API |
| `exception` | Exceções de negócio |
| `security` | Emissão e leitura de JWT, filtro de autenticação e respostas JSON para 401 e 403 |
| `config` | Segurança, tratamento global de erros e OpenAPI |

## Endpoints

| Método | Rota | Autenticação | Sucesso | Erros principais |
|---|---|---|---|---|
| POST | `/auth/register` | Não | 200 + tokens | 400, 409 |
| POST | `/auth/login` | Não | 200 + tokens | 400, 401 |
| GET | `/accounts/me` | JWT | 200 | 401 |
| POST | `/mfa/setup` | JWT | 200 + segredo e URI | 401, 409 |
| POST | `/mfa/enable` | JWT | 200 | 400, 401, 409 |
| POST | `/transfers` | JWT | 200 ou 202 | 400, 401, 404, 409 |
| POST | `/transfers/confirm-mfa` | JWT | 200 | 400, 401, 403, 404, 409 |
| GET | `/transfers` | JWT | 200 + extrato | 401 |

A documentação interativa fica em `/swagger-ui.html`.

## Segurança

- Sessão sem estado: cada requisição leva o token no cabeçalho `Authorization: Bearer`. Por não usar cookies de sessão, a proteção CSRF está desativada.
- Cada JWT declara o tipo (`access` ou `refresh`) e somente o de acesso autentica requisições.
- O identificador do usuário é lido do token assinado. Nenhum endpoint recebe o id da conta de origem.
- A confirmação de MFA verifica se a transferência pertence a quem chama.
- O extrato expõe da outra parte apenas a chave PIX.
- O front-end insere dados da API com `textContent`, sem interpretar HTML.
- O token fica em `sessionStorage` e é descartado ao fechar a aba.

## Tratamento de erros

O `GlobalExceptionHandler` e o `JsonSecurityErrorHandler` produzem o mesmo formato:

```json
{ "status": 409, "message": "E-mail já cadastrado", "timestamp": "2026-12-05T01:09:07Z" }
```

Erros inesperados retornam 500 com mensagem genérica; os detalhes ficam apenas no log do servidor.
