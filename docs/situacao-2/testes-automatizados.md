# Testes automatizados

Ferramentas: JUnit 5, Spring Boot Test, MockMvc e Spring Security Test. Os testes de integração usam o banco H2 em memória.

```bash
./mvnw test
```

## Resultado

Execução local em 04/12/2026: **51 testes, 0 falhas, 0 erros, 0 ignorados**.

| Classe | Tipo | Testes | O que cobre |
|---|---|---:|---|
| `AuthIntegrationTest` | Integração | 5 | Cadastro, login e rejeições |
| `AccountControllerTest` | Integração | 2 | Dados da própria conta e acesso sem token |
| `MfaIntegrationTest` | Integração | 4 | Ativação do MFA e fluxo de valor alto |
| `TransferSecurityTest` | Integração | 8 | Transferências, extrato e posse do desafio |
| `ValidationTest` | Integração | 3 | Entradas inválidas |
| `ErrorHandlingTest` | Integração | 7 | Formato padrão de erro |
| `StaticFrontendTest` | Integração | 14 | Entrega do front-end e proteção da API |
| `ProdProfileConfigTest` | Configuração | 2 | Perfil de produção sem segredos |
| `JwtServiceTest` | Unitário | 3 | Emissão e validação de token |
| `MfaServiceTest` | Unitário | 3 | Segredo e verificação de código |
| **Total** | | **51** | |

A relação teste a teste está no [plano de testes](../situacao-3/plano-de-testes.md).

## Verificação manual do front-end

Não há testes automatizados de JavaScript. Os testes de `StaticFrontendTest` confirmam que os arquivos são entregues; o comportamento das telas é coberto pelos casos manuais do plano de testes.

## Limitações dos testes

- `zeroAmountTransferRejected` e `negativeAmountRejected` enviam a requisição sem token e aceitam qualquer erro 4xx. A resposta é 401, portanto eles não exercitam a validação do valor.
- `userCannotSeeOtherUsersTransfers` verifica apenas o status 200; o conteúdo do extrato é conferido por `statementShowsDirectionAndDoesNotLeakSensitiveFields`.
- `enableWithWrongCodeReturns400AndIsAudited` roda dentro de uma transação de teste, o que faz o registro de auditoria parecer gravado. Fora dos testes ele é revertido.
- Não há testes de concorrência, carga ou contra um PostgreSQL real.

## Limitações conhecidas

Itens 1 a 3 reproduzidos em 04/12/2026 com a aplicação no perfil `prod` sobre PostgreSQL 16; os demais vêm da leitura do código.

| Nº | Limitação | Efeito |
|---|---|---|
| 1 | Auditoria gravada na mesma transação que é revertida pelo erro | `MFA_FAILED`, `MFA_ENABLE_FAILED` e `TRANSFER_BLOCKED_NO_MFA` não ficam no banco |
| 2 | Marcação de falha revertida junto com a exceção | Com saldo insuficiente na confirmação, a transferência continua `PENDING_MFA` em vez de `FAILED` |
| 3 | O token de renovação não é diferenciado do token de acesso | O refresh token (7 dias) é aceito para acessar a API |
| 4 | Sem controle de concorrência no saldo | Requisições simultâneas podem gastar o mesmo saldo |
| 5 | Sem limite de tentativas nem expiração do desafio MFA | O código pode ser tentado repetidamente |
| 6 | Sem *rate limit* | A dependência bucket4j e a propriedade `app.rate-limit` existem, mas nenhum filtro as usa |
| 7 | Segredo TOTP armazenado sem criptografia | Quem ler o banco consegue gerar códigos |
