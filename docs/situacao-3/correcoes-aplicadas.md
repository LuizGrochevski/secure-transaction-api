# Correções aplicadas

Os 5 testadores não reportaram defeitos ([avaliações](avaliacoes/)). Os três defeitos abaixo foram encontrados na verificação interna e corrigidos em 04/12/2026, antes dos testes com usuários. Um quarto problema apareceu no [reteste em produção](#defeito-encontrado-no-reteste-em-produção-07122026).

| Nº | Defeito | Causa | Correção | Commit |
|---|---|---|---|---|
| 1 | O registro de auditoria das falhas era revertido junto com a transação | A auditoria era gravada na transação da operação, e a exceção lançada em seguida revertia tudo | Caminhos de falha com exceções próprias declaradas em `noRollbackFor` | `6da0937` (primeira versão), `2ff457d` (definitiva) |
| 2 | Transferência sem saldo na confirmação do MFA ficava presa em `PENDING_MFA` | A mudança para `FAILED` era revertida pela exceção de saldo insuficiente | `InsufficientBalanceException` em `noRollbackFor`; a falha passou a ser auditada (`TRANSFER_FAILED`) | `aa0ab73` |
| 3 | O refresh token era aceito como token de acesso | Os dois tokens tinham o mesmo conteúdo, e o filtro conferia apenas se o token era válido | Claim `type` no JWT; o filtro aceita somente `access` | `3c158d3` |

## Troca de `REQUIRES_NEW` por `noRollbackFor`

A primeira correção do defeito 1 (`6da0937`) gravava a auditoria em transação própria (`Propagation.REQUIRES_NEW`). Isso exige uma segunda conexão enquanto a primeira continua ocupada. Com o pool de 5 conexões e requisições simultâneas, o pool se esgotava.

Em `2ff457d` a auditoria voltou para a transação da operação, usando uma só conexão. Os caminhos de falha que precisam manter o registro declaram `noRollbackFor` e lançam a exceção sem alterar saldos.

Verificação manual em 04/12/2026, no perfil `prod` com PostgreSQL 16: cadastros simultâneos em grupos de 5 e de 10 terminaram sem erro 500.

## Defeito encontrado no reteste em produção (07/12/2026)

Encontrado pelo desenvolvedor ao repetir uma transferência de R$ 600 na aplicação publicada, depois dos testes com usuários: apareceram duas transações, uma delas `PENDING_MFA`, e o extrato do recebedor mostrava "+ R$ 600" sem confirmação.

| Defeito | Causa | Correção | Commit |
|---|---|---|---|
| Transferência não confirmada aparecia como valor creditado e debitado | O extrato devolvia todas as situações para as duas partes, e a tela punha sinal +/− em todas | O recebedor só vê transferências `COMPLETED`; quem envia vê as demais sem sinal, e a pendente aparece como "Aguardando confirmação" | `5b99408` |
| Era possível registrar transferências idênticas em sequência | O backend não verificava repetição (o botão já era desabilitado durante o envio) | Mesma origem, destino e valor em menos de 5 segundos retorna 409 | `5b99408` |

O saldo do recebedor **não** era alterado por transferência pendente: o crédito só ocorre na confirmação. O defeito era de exibição. Testes: `PendingTransferTest`.

## Itens não corrigidos

Não há item pendente vindo dos testadores. As limitações conhecidas do projeto estão em [testes automatizados](../situacao-2/testes-automatizados.md#limitações-dos-testes).

## Reteste

`./mvnw test` em 07/12/2026, após a correção do reteste: 59 testes, nenhuma falha.
