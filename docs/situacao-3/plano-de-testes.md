# Plano de testes

## Verificação e validação

| | Verificação | Validação |
|---|---|---|
| Pergunta | O produto está sendo construído corretamente? | O produto certo está sendo construído? |
| Como | Testes automatizados, análise estática e integração contínua | Uso do sistema publicado por 5 pessoas e casos manuais |
| Quem | Desenvolvedor e GitHub Actions | Testadores convidados |
| Registro | Relatórios do Surefire | [Formulário](formulario-testadores.md), [avaliações](avaliacoes/) e [correções](correcoes-aplicadas.md) |

## Critérios

- **Entrada:** build concluído e aplicação publicada.
- **Aprovação:** todos os testes automatizados passam e os casos manuais produzem o resultado esperado.
- **Defeitos:** cada problema relatado é registrado em [correções aplicadas](correcoes-aplicadas.md), com a decisão tomada.

## Verificação: testes automatizados

Comando: `./mvnw test`. Execução local em 04/12/2026: 51 testes aprovados.

| Categoria | Testes |
|---|---:|
| Autenticação e cadastro | 5 |
| Conta | 2 |
| Autenticação em dois fatores | 7 |
| Transferências e controle de acesso | 8 |
| Validação de entrada | 3 |
| Tratamento de erros | 7 |
| Token JWT | 3 |
| Front-end | 14 |
| Configuração de produção | 2 |
| **Total** | **51** |

São 41 métodos de teste; o teste parametrizado do front-end roda 11 vezes, o que totaliza 51 testes. Ressalvas sobre alguns deles estão em [limitações dos testes](../situacao-2/testes-automatizados.md#limitações-dos-testes).

### Autenticação e cadastro (5)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT01 | `AuthIntegrationTest.registerCreatesUserAndReturnsTokens` | Cadastro cria o usuário e devolve os tokens | 1 |
| CT02 | `AuthIntegrationTest.registerDuplicateEmailFails` | Cadastro com e-mail repetido é recusado | 1 |
| CT03 | `AuthIntegrationTest.loginWithValidCredentialsReturnsTokens` | Login correto devolve token | 1 |
| CT04 | `AuthIntegrationTest.loginWithWrongPasswordFails` | Login com senha errada é recusado | 1 |
| CT05 | `AuthIntegrationTest.shortPasswordRejected` | Senha curta é recusada (400) | 1 |

### Conta (2)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT06 | `AccountControllerTest.authenticatedUserSeesOwnAccount` | Usuário autenticado vê e-mail, chave, saldo e MFA, sem id | 1 |
| CT07 | `AccountControllerTest.accountWithoutTokenIsUnauthorized` | Consulta sem token retorna 401 | 1 |

### Autenticação em dois fatores (7)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT08 | `MfaIntegrationTest.setupAndEnableWithValidCodeActivatesMfaAndAllowsLargeTransfer` | Gerar, ativar e concluir transferência de R$ 600 | 1 |
| CT09 | `MfaIntegrationTest.enableWithWrongCodeReturns400AndIsAudited` | Código errado na ativação retorna 400 | 1 |
| CT10 | `MfaIntegrationTest.largeTransferWithoutMfaEnabledReturns409` | R$ 500 sem MFA retorna 409 | 1 |
| CT11 | `MfaIntegrationTest.setupWhenMfaAlreadyEnabledReturns409` | Gerar segredo com MFA ativo retorna 409 | 1 |
| CT12 | `MfaServiceTest.generateSecretReturnsNonNull` | Segredo gerado não é vazio | 1 |
| CT13 | `MfaServiceTest.verifyNullSecretReturnsFalse` | Verificação sem segredo é falsa | 1 |
| CT14 | `MfaServiceTest.verifyWrongCodeReturnsFalse` | Código errado é recusado | 1 |

### Transferências e controle de acesso (8)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT15 | `TransferSecurityTest.transferWithoutTokenIsUnauthorized` | Transferência sem token retorna 401 | 1 |
| CT16 | `TransferSecurityTest.smallTransferCompletesWithoutMfa` | R$ 10 conclui sem MFA | 1 |
| CT17 | `TransferSecurityTest.largeTransferReturns202WithChallengeId` | R$ 600 retorna 202 com desafio | 1 |
| CT18 | `TransferSecurityTest.userCannotSeeOtherUsersTransfers` | Consulta do extrato por outro usuário responde 200 | 1 |
| CT19 | `TransferSecurityTest.statementShowsDirectionAndDoesNotLeakSensitiveFields` | Extrato mostra o sentido e não vaza hash nem segredo | 1 |
| CT20 | `TransferSecurityTest.insufficientBalanceFails` | Valor acima do saldo retorna 400 | 1 |
| CT21 | `TransferSecurityTest.transferToSelfFails` | Transferência para a própria chave retorna 400 | 1 |
| CT22 | `TransferSecurityTest.confirmMfaWithWrongUserIsForbidden` | Confirmar desafio de outra pessoa retorna 403 (IDOR) | 1 |

### Validação de entrada (3)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT23 | `ValidationTest.invalidEmailRejected` | E-mail inválido retorna 400 | 1 |
| CT24 | `ValidationTest.zeroAmountTransferRejected` | Valor zero sem token retorna erro 4xx | 1 |
| CT25 | `ValidationTest.negativeAmountRejected` | Valor negativo sem token retorna erro 4xx | 1 |

### Tratamento de erros (7)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT26 | `ErrorHandlingTest.validationErrorReturns400InStandardFormat` | Erro de validação no formato padrão | 1 |
| CT27 | `ErrorHandlingTest.malformedJsonReturns400` | JSON malformado retorna 400 | 1 |
| CT28 | `ErrorHandlingTest.missingTokenReturns401` | Sem token retorna 401 no formato padrão | 1 |
| CT29 | `ErrorHandlingTest.wrongPasswordReturns401` | Senha errada retorna 401 com mensagem | 1 |
| CT30 | `ErrorHandlingTest.unknownPixKeyReturns404` | Chave inexistente retorna 404 | 1 |
| CT31 | `ErrorHandlingTest.duplicateEmailReturns409` | E-mail repetido retorna 409 | 1 |
| CT32 | `ErrorHandlingTest.amountWithMoreThanTwoDecimalsReturns400` | Mais de 2 casas decimais retorna 400 | 1 |

### Token JWT (3)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT33 | `JwtServiceTest.generateAndValidateAccessToken` | Token gerado é válido e carrega id e e-mail | 1 |
| CT34 | `JwtServiceTest.invalidTokenReturnsFalse` | Token malformado é inválido | 1 |
| CT35 | `JwtServiceTest.differentSecretsProduceDifferentTokens` | Token de outra chave é recusado | 1 |

### Front-end (14)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT36 | `StaticFrontendTest.staticFilesArePublic` | Arquivo estático acessível sem token (11 execuções, uma por arquivo) | 11 |
| CT37 | `StaticFrontendTest.rootServesLoginPage` | A raiz abre a tela de login | 1 |
| CT38 | `StaticFrontendTest.loginPageIsInPortuguese` | Tela de login declarada em português | 1 |
| CT39 | `StaticFrontendTest.apiStillRequiresToken` | A API continua exigindo token | 1 |

### Configuração de produção (2)

| Caso | Método | Resultado esperado | Execuções |
|---|---|---|---:|
| CT40 | `ProdProfileConfigTest.sensitiveValuesComeFromEnvironmentWithoutDefaults` | Segredos vêm do ambiente, sem padrão | 1 |
| CT41 | `ProdProfileConfigTest.h2ConsoleIsDisabledInProduction` | Console H2 desativado | 1 |

## Validação: casos manuais

Os resultados são registrados por cada testador no formulário.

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
