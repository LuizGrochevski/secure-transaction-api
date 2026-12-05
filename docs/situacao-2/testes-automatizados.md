# Testes automatizados

Ferramentas: JUnit 5, Spring Boot Test, MockMvc e Spring Security Test. Os testes de integração usam o banco H2 em memória.

```bash
./mvnw test
```

## Resultado

Execução local em 04/12/2026: **57 testes, 0 falhas, 0 erros, 0 ignorados**.

| Classe | Tipo | Testes | O que cobre |
|---|---|---:|---|
| `AuthIntegrationTest` | Integração | 6 | Cadastro, login, rejeições e recusa do refresh token |
| `AccountControllerTest` | Integração | 2 | Dados da própria conta e acesso sem token |
| `MfaIntegrationTest` | Integração | 4 | Ativação do MFA e fluxo de valor alto |
| `AuditPersistenceTest` | Integração sem transação de teste | 4 | Auditoria de falhas gravada e transferência marcada como `FAILED` |
| `TransferSecurityTest` | Integração | 8 | Transferências, extrato e posse do desafio |
| `ValidationTest` | Integração | 3 | Entradas inválidas |
| `ErrorHandlingTest` | Integração | 7 | Formato padrão de erro |
| `StaticFrontendTest` | Integração | 14 | Entrega do front-end e proteção da API |
| `ProdProfileConfigTest` | Configuração | 2 | Perfil de produção sem segredos |
| `JwtServiceTest` | Unitário | 4 | Emissão, validação e tipo do token |
| `MfaServiceTest` | Unitário | 3 | Segredo e verificação de código |
| **Total** | | **57** | |

A relação teste a teste está no [plano de testes](../situacao-3/plano-de-testes.md).

## Verificação manual do front-end

Não há testes automatizados de JavaScript. Os testes de `StaticFrontendTest` confirmam que os arquivos são entregues; o comportamento das telas é coberto pelos casos manuais do plano de testes.

## Limitações dos testes

- `userCannotSeeOtherUsersTransfers` verifica apenas o status 200; o conteúdo do extrato é conferido por `statementShowsDirectionAndDoesNotLeakSensitiveFields`.
- Não há testes automatizados de concorrência, de carga ou contra um PostgreSQL real.

## Defeitos corrigidos em 04/12/2026

| Defeito | Correção | Teste |
|---|---|---|
| Auditoria de falhas revertida junto com a operação | `AuditService.log` grava em transação própria (`REQUIRES_NEW`) | `AuditPersistenceTest` |
| Confirmação sem saldo deixava a transferência pendente | Status `FAILED` persistido e evento `TRANSFER_FAILED` | `AuditPersistenceTest.confirmationWithoutBalanceMarksTransferAsFailedAndAudits` |
| Refresh token aceito para acessar a API | Claim de tipo no JWT; o filtro só aceita tokens de acesso | `AuthIntegrationTest.refreshTokenIsRejectedAsAccessToken` |
| Testes de valor zero e negativo paravam no 401 | Passam a enviar token válido e a exigir 400 | `ValidationTest` |

## Limitações conhecidas

O item 1 foi reproduzido em 04/12/2026 com a aplicação no perfil `prod` sobre PostgreSQL 16; os demais vêm da leitura do código.

| Nº | Limitação | Efeito |
|---|---|---|
| 1 | A auditoria em transação própria exige uma segunda conexão enquanto a primeira está ocupada, e o pool de produção tem 5 | Com 5 cadastros simultâneos, 1 falhou com erro 500 após cerca de 30 s; com 10, falharam 6 |
| 2 | Sem controle de concorrência no saldo | Requisições simultâneas podem gastar o mesmo saldo |
| 3 | Sem limite de tentativas nem expiração do desafio MFA | O código pode ser tentado repetidamente |
| 4 | Sem *rate limit* | A dependência bucket4j e a propriedade `app.rate-limit` existem, mas nenhum filtro as usa |
| 5 | Segredo TOTP armazenado sem criptografia | Quem ler o banco consegue gerar códigos |
| 6 | Não há endpoint para usar o refresh token | A sessão termina em 15 minutos e exige novo login |
