# Diagrama de sequência: transferência com MFA

Cenário: pessoa autenticada, com MFA ativo, transfere R$ 500,00 ou mais.

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente
    participant F as Navegador (painel)
    participant J as JwtAuthFilter
    participant TC as TransferController
    participant TS as TransferService
    participant M as MfaService
    participant DB as Banco de dados

    C->>F: informa chave PIX e valor
    F->>J: POST /transfers (Bearer token)
    J->>J: valida assinatura e validade
    J->>TC: requisição com AuthUser
    TC->>TS: initiate(userId, pedido, ip)
    TS->>DB: busca conta de origem e de destino
    TS->>TS: valida destino, saldo e limite de MFA

    alt MFA inativo
        TS->>DB: auditoria TRANSFER_BLOCKED_NO_MFA
        TS-->>F: 409 Ative o MFA
    else MFA ativo
        TS->>DB: grava transferência PENDING_MFA com challengeId
        TS->>DB: auditoria TRANSFER_PENDING_MFA
        TS-->>TC: PENDING_MFA
        TC-->>F: 202 Accepted + challengeId
        F->>C: abre a janela de confirmação
        C->>F: digita o código do aplicativo
        F->>J: POST /transfers/confirm-mfa
        J->>TC: requisição com AuthUser
        TC->>TS: confirmMfa(userId, pedido, ip)
        TS->>DB: busca transferência pelo challengeId

        alt desafio de outro usuário
            TS-->>F: 403 Forbidden
        else transferência já processada
            TS-->>F: 409 Conflict
        else dono e pendente
            TS->>M: verify(segredo, código)
            alt código inválido
                M-->>TS: false
                TS->>DB: auditoria MFA_FAILED
                TS-->>F: 400 Código MFA inválido
            else código válido
                M-->>TS: true
                TS->>TS: confere o saldo novamente
                alt saldo insuficiente
                    TS->>DB: transferência FAILED e auditoria TRANSFER_FAILED
                    TS-->>F: 400 Saldo insuficiente
                else saldo suficiente
                    TS->>DB: debita origem e credita destino
                    TS->>DB: transferência COMPLETED, challengeId nulo
                    TS->>DB: auditoria TRANSFER_COMPLETED
                    TS-->>TC: COMPLETED
                    TC-->>F: 200 OK
                    F->>TC: GET /accounts/me e GET /transfers
                    F->>C: mensagem de sucesso
                end
            end
        end
    end
```
