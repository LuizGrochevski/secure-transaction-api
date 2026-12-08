# Plano de testes

## Verificação e validação

| | Verificação | Validação |
|---|---|---|
| Pergunta | O produto está sendo construído corretamente? | O produto certo está sendo construído? |
| Como | Testes automatizados, revisão interna, análise estática e integração contínua | Uso do sistema publicado |
| Quem | Desenvolvedor e GitHub Actions | 5 usuários convidados |
| Registro | Relatórios do Surefire e [correções](correcoes-aplicadas.md) | [Formulário](formulario-testadores.md) e [avaliações](avaliacoes/) |

## Critérios

- **Entrada:** build concluído e aplicação publicada.
- **Aprovação:** todos os testes automatizados passam e os casos manuais produzem o resultado esperado.
- **Defeitos:** cada problema relatado é registrado em [correções aplicadas](correcoes-aplicadas.md), com a decisão tomada.

## Verificação: testes automatizados

Comando: `./mvnw test`. Execução local em 07/12/2026: 59 testes aprovados.

| Categoria | Testes |
|---|---:|
| Autenticação e cadastro | 6 |
| Conta | 2 |
| Autenticação em dois fatores | 7 |
| Transferências e controle de acesso | 8 |
| Validação de entrada | 3 |
| Tratamento de erros | 7 |
| Token JWT | 4 |
| Front-end | 14 |
| Configuração de produção | 2 |
| Persistência da auditoria | 4 |
| Extrato e dupla submissão | 2 |
| **Total** | **59** |

São 49 métodos de teste; o teste parametrizado do front-end roda 11 vezes, o que totaliza 59 testes. Ressalvas sobre alguns deles estão em [limitações dos testes](../situacao-2/testes-automatizados.md#limitações-dos-testes).

### Autenticação e cadastro (6)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT01 | `AuthIntegrationTest.registerCreatesUserAndReturnsTokens` | Cadastro cria o usuário e devolve os tokens | 1 |
| CT02 | `AuthIntegrationTest.registerDuplicateEmailFails` | Cadastro com e-mail repetido é recusado | 1 |
| CT03 | `AuthIntegrationTest.loginWithValidCredentialsReturnsTokens` | Login correto devolve token | 1 |
| CT04 | `AuthIntegrationTest.loginWithWrongPasswordFails` | Login com senha errada é recusado | 1 |
| CT05 | `AuthIntegrationTest.shortPasswordRejected` | Senha curta é recusada (400) | 1 |
| CT06 | `AuthIntegrationTest.refreshTokenIsRejectedAsAccessToken` | Refresh token no cabeçalho `Authorization` retorna 401 | 1 |

### Conta (2)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT07 | `AccountControllerTest.authenticatedUserSeesOwnAccount` | Usuário autenticado vê e-mail, chave, saldo e MFA, sem id | 1 |
| CT08 | `AccountControllerTest.accountWithoutTokenIsUnauthorized` | Consulta sem token retorna 401 | 1 |

### Autenticação em dois fatores (7)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT09 | `MfaIntegrationTest.setupAndEnableWithValidCodeActivatesMfaAndAllowsLargeTransfer` | Gerar, ativar e concluir transferência de R$ 600 | 1 |
| CT10 | `MfaIntegrationTest.enableWithWrongCodeReturns400AndIsAudited` | Código errado na ativação retorna 400 | 1 |
| CT11 | `MfaIntegrationTest.largeTransferWithoutMfaEnabledReturns409` | R$ 500 sem MFA retorna 409 | 1 |
| CT12 | `MfaIntegrationTest.setupWhenMfaAlreadyEnabledReturns409` | Gerar segredo com MFA ativo retorna 409 | 1 |
| CT13 | `MfaServiceTest.generateSecretReturnsNonNull` | Segredo gerado não é vazio | 1 |
| CT14 | `MfaServiceTest.verifyNullSecretReturnsFalse` | Verificação sem segredo é falsa | 1 |
| CT15 | `MfaServiceTest.verifyWrongCodeReturnsFalse` | Código errado é recusado | 1 |

### Transferências e controle de acesso (8)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT16 | `TransferSecurityTest.transferWithoutTokenIsUnauthorized` | Transferência sem token retorna 401 | 1 |
| CT17 | `TransferSecurityTest.smallTransferCompletesWithoutMfa` | R$ 10 conclui sem MFA | 1 |
| CT18 | `TransferSecurityTest.largeTransferReturns202WithChallengeId` | R$ 600 retorna 202 com desafio | 1 |
| CT19 | `TransferSecurityTest.userCannotSeeOtherUsersTransfers` | Consulta do extrato por outro usuário responde 200 | 1 |
| CT20 | `TransferSecurityTest.statementShowsDirectionAndDoesNotLeakSensitiveFields` | Extrato mostra o sentido e não vaza hash nem segredo | 1 |
| CT21 | `TransferSecurityTest.insufficientBalanceFails` | Valor acima do saldo retorna 400 | 1 |
| CT22 | `TransferSecurityTest.transferToSelfFails` | Transferência para a própria chave retorna 400 | 1 |
| CT23 | `TransferSecurityTest.confirmMfaWithWrongUserIsForbidden` | Confirmar desafio de outra pessoa retorna 403 (IDOR) | 1 |

### Validação de entrada (3)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT24 | `ValidationTest.invalidEmailRejected` | E-mail inválido retorna 400 | 1 |
| CT25 | `ValidationTest.zeroAmountTransferRejected` | Valor zero com token válido retorna 400 | 1 |
| CT26 | `ValidationTest.negativeAmountRejected` | Valor negativo com token válido retorna 400 | 1 |

### Tratamento de erros (7)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT27 | `ErrorHandlingTest.validationErrorReturns400InStandardFormat` | Erro de validação no formato padrão | 1 |
| CT28 | `ErrorHandlingTest.malformedJsonReturns400` | JSON malformado retorna 400 | 1 |
| CT29 | `ErrorHandlingTest.missingTokenReturns401` | Sem token retorna 401 no formato padrão | 1 |
| CT30 | `ErrorHandlingTest.wrongPasswordReturns401` | Senha errada retorna 401 com mensagem | 1 |
| CT31 | `ErrorHandlingTest.unknownPixKeyReturns404` | Chave inexistente retorna 404 | 1 |
| CT32 | `ErrorHandlingTest.duplicateEmailReturns409` | E-mail repetido retorna 409 | 1 |
| CT33 | `ErrorHandlingTest.amountWithMoreThanTwoDecimalsReturns400` | Mais de 2 casas decimais retorna 400 | 1 |

### Token JWT (4)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT34 | `JwtServiceTest.generateAndValidateAccessToken` | Token gerado é válido e carrega id e e-mail | 1 |
| CT35 | `JwtServiceTest.invalidTokenReturnsFalse` | Token malformado é inválido | 1 |
| CT36 | `JwtServiceTest.differentSecretsProduceDifferentTokens` | Token de outra chave é recusado | 1 |
| CT37 | `JwtServiceTest.onlyAccessTokenIsRecognizedAsAccess` | Apenas o token de acesso é reconhecido como tal | 1 |

### Front-end (14)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT38 | `StaticFrontendTest.staticFilesArePublic` | Arquivo estático acessível sem token (11 execuções, uma por arquivo) | 11 |
| CT39 | `StaticFrontendTest.rootServesLoginPage` | A raiz abre a tela de login | 1 |
| CT40 | `StaticFrontendTest.loginPageIsInPortuguese` | Tela de login declarada em português | 1 |
| CT41 | `StaticFrontendTest.apiStillRequiresToken` | A API continua exigindo token | 1 |

### Configuração de produção (2)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT42 | `ProdProfileConfigTest.sensitiveValuesComeFromEnvironmentWithoutDefaults` | Segredos vêm do ambiente, sem padrão | 1 |
| CT43 | `ProdProfileConfigTest.h2ConsoleIsDisabledInProduction` | Console H2 desativado | 1 |

### Persistência da auditoria (4)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT44 | `AuditPersistenceTest.blockedTransferWithoutMfaIsAudited` | Bloqueio por falta de MFA: auditado, sem transferência e sem mudança de saldo | 1 |
| CT45 | `AuditPersistenceTest.wrongCodeOnEnableIsAudited` | Código errado na ativação: auditado, MFA inativo e saldos iguais | 1 |
| CT46 | `AuditPersistenceTest.wrongCodeOnConfirmationIsAudited` | Código errado na confirmação: auditado, transferência pendente e saldos iguais | 1 |
| CT47 | `AuditPersistenceTest.confirmationWithoutBalanceMarksTransferAsFailedAndAudits` | Sem saldo na confirmação: `FAILED`, auditado e saldos de origem e destino iguais | 1 |

### Extrato e dupla submissão (2)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT48 | `PendingTransferTest.pendingTransferCreditsNothingAndIsHiddenFromRecipientUntilConfirmed` | Pendente não altera saldos nem aparece para o recebedor; após confirmar, aparece | 1 |
| CT49 | `PendingTransferTest.identicalTransferWithinFiveSecondsIsRejected` | Repetição em menos de 5 segundos retorna 409 | 1 |

## Validação com usuários

Cinco pessoas usaram a aplicação publicada no Render em 05 e 06/12/2026. Nenhuma relatou falha. Quatro enviaram print, todos com o MFA ativo e uma transferência de R$ 500 ou mais concluída com o segundo fator. Detalhes nas [avaliações](avaliacoes/) e nos [laudos](avaliacoes/Laudos-de-Teste-PIT-II.pdf).

A **verificação** (testes automatizados e revisão interna) encontrou os três defeitos descritos em [correções aplicadas](correcoes-aplicadas.md). A **validação** (5 usuários) não apontou novos defeitos. Um reteste do desenvolvedor em produção encontrou depois o problema de exibição no extrato, já corrigido.

## Validação: casos manuais

Roteiro sugerido aos testadores. O formulário registra o que cada um testou, sem resultado por caso.

| Caso | Ação | Resultado esperado |
|---|---|---|
| CM01 | Criar conta com dados válidos | Painel abre com saldo de R$ 1.000,00 e chave PIX |
| CM02 | Criar conta com senha de menos de 12 caracteres | Mensagem de erro; conta não criada |
| CM03 | Entrar com senha errada | "E-mail ou senha inválidos" |
| CM04 | Copiar a chave PIX | Chave vai para a área de transferência |
| CM05 | Transferir R$ 10,00 para outra conta | Concluída; saldo e extrato atualizados |
| CM06 | Transferir para chave inexistente | "Chave PIX de destino não encontrada" |
| CM07 | Transferir para a própria chave | Operação recusada com mensagem |
| CM08 | Transferir R$ 600,00 sem MFA | Pedido para ativar o MFA |
| CM09 | Ativar o MFA pelo QR Code | MFA aparece como ativo |
| CM10 | Transferir R$ 600,00 com código errado | "Código MFA inválido"; nada debitado |
| CM11 | Transferir R$ 600,00 com código correto | Concluída; saldo atualizado |
| CM12 | Cancelar a janela de confirmação | Nada debitado |
| CM13 | Conferir o extrato da conta de destino | Transferência aparece como recebida |
| CM14 | Sair e tentar abrir o painel | Volta para a tela de login |
| CM15 | Usar o sistema no celular | Telas legíveis e utilizáveis |
