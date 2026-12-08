# Testes automatizados

Ferramentas: JUnit 5, Spring Boot Test, MockMvc e Spring Security Test. Os testes de integração usam o banco H2 em memória.

```bash
./mvnw test
```

## Resultado

Execução local em 07/12/2026: **59 testes, 0 falhas, 0 erros, 0 ignorados**.

| Classe | Tipo | Testes | O que cobre |
|---|---|---:|---|
| `AuthIntegrationTest` | Integração | 6 | Cadastro, login, rejeições e recusa do refresh token |
| `AccountControllerTest` | Integração | 2 | Dados da própria conta e acesso sem token |
| `MfaIntegrationTest` | Integração | 4 | Ativação do MFA e fluxo de valor alto |
| `AuditPersistenceTest` | Integração sem transação de teste | 4 | Falhas auditadas sem alteração de saldo; transferência marcada como `FAILED` |
| `TransferSecurityTest` | Integração | 8 | Transferências, extrato e posse do desafio |
| `PendingTransferTest` | Integração sem transação de teste | 2 | Pendência sem crédito e envio duplicado |
| `ValidationTest` | Integração | 3 | Entradas inválidas |
| `ErrorHandlingTest` | Integração | 7 | Formato padrão de erro |
| `StaticFrontendTest` | Integração | 14 | Entrega do front-end e proteção da API |
| `ProdProfileConfigTest` | Configuração | 2 | Perfil de produção sem segredos |
| `JwtServiceTest` | Unitário | 4 | Emissão, validação e tipo do token |
| `MfaServiceTest` | Unitário | 3 | Segredo e verificação de código |
| **Total** | | **59** | |

A relação teste a teste está no [plano de testes](../situacao-3/plano-de-testes.md).

## Verificação manual do front-end

Não há testes automatizados de JavaScript. Os testes de `StaticFrontendTest` confirmam que os arquivos são entregues; o comportamento das telas é coberto pelos casos manuais do plano de testes.

## Limitações dos testes

- `userCannotSeeOtherUsersTransfers` verifica apenas o status 200; o conteúdo do extrato é conferido por `statementShowsDirectionAndDoesNotLeakSensitiveFields`.
- Não há testes automatizados de concorrência, de carga ou contra um PostgreSQL real.

## Defeitos corrigidos em 04/12/2026

| Defeito | Correção | Teste |
|---|---|---|
| Auditoria de falhas revertida junto com a operação | Os caminhos de falha usam `noRollbackFor`, e o registro é confirmado na mesma transação | `AuditPersistenceTest` |
| Confirmação sem saldo deixava a transferência pendente | Status `FAILED` persistido e evento `TRANSFER_FAILED` | `AuditPersistenceTest.confirmationWithoutBalanceMarksTransferAsFailedAndAudits` |
| Refresh token aceito para acessar a API | Claim de tipo no JWT; o filtro só aceita tokens de acesso | `AuthIntegrationTest.refreshTokenIsRejectedAsAccessToken` |
| Testes de valor zero e negativo paravam no 401 | Passam a enviar token válido e a exigir 400 | `ValidationTest` |

## Limitações conhecidas

Levantadas pela leitura do código.

| Nº | Limitação | Efeito |
|---|---|---|
| 1 | Sem controle de concorrência no saldo | Requisições simultâneas podem gastar o mesmo saldo |
| 2 | Sem limite de tentativas nem expiração do desafio MFA | O código pode ser tentado repetidamente |
| 3 | Sem *rate limit* | A dependência bucket4j e a propriedade `app.rate-limit` existem, mas nenhum filtro as usa |
| 4 | Segredo TOTP armazenado sem criptografia | Quem ler o banco consegue gerar códigos |
| 5 | Não há endpoint para usar o refresh token | A sessão termina em 15 minutos e exige novo login |
| 6 | A recusa de transferência duplicada não é atômica | Duas requisições exatamente simultâneas podem passar |

## Concorrência no cadastro

Verificação manual em 04/12/2026, no perfil `prod` sobre PostgreSQL 16 com o pool padrão de 5 conexões: cadastros simultâneos em grupos de 5 e de 10 terminaram sem erro 500. Com a auditoria em transação separada, versão intermediária descartada, o pool se esgotava nesse mesmo cenário.
