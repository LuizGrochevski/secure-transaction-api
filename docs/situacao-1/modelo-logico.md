# Projeto de dados: modelo lógico

## Esquema relacional

Notação: **PK** chave primária, **FK** chave estrangeira, **UK** valor único.

```mermaid
erDiagram
    users ||--o| accounts : "user_id"
    accounts ||--o{ transfers : "from_account_id"
    accounts ||--o{ transfers : "to_account_id"

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar mfa_secret
        boolean mfa_enabled
        timestamptz created_at
    }
    accounts {
        bigint id PK
        bigint user_id FK, UK
        numeric balance
        varchar pix_key UK
    }
    transfers {
        bigint id PK
        bigint from_account_id FK
        bigint to_account_id FK
        numeric amount
        varchar status
        varchar challenge_id
        timestamptz created_at
    }
    audit_logs {
        bigint id PK
        bigint user_id
        varchar action
        varchar resource
        varchar details
        varchar ip_address
        timestamptz created_at
    }
```

- **users** (<u>id</u>, email, password_hash, mfa_secret, mfa_enabled, created_at)
- **accounts** (<u>id</u>, user_id → users, balance, pix_key)
- **transfers** (<u>id</u>, from_account_id → accounts, to_account_id → accounts, amount, status, challenge_id, created_at)
- **audit_logs** (<u>id</u>, user_id, action, resource, details, ip_address, created_at)

## Normalização

**1ª forma normal.** Todos os atributos são atômicos e não há grupos repetidos. As transferências de uma conta ficam em linhas próprias, não em uma lista dentro da conta.

**2ª forma normal.** Todas as tabelas têm chave primária simples (`id`), portanto não existe dependência parcial de chave.

**3ª forma normal.** Não há atributo não chave que dependa de outro atributo não chave. O e-mail do titular não é repetido em `accounts` nem em `transfers`: é obtido pelas chaves estrangeiras.

**Observações de projeto.**

- `accounts.balance` poderia ser calculado a partir das transferências, mas o saldo inicial não é registrado como transferência. Ele é mantido como atributo próprio e atualizado na mesma transação de banco que conclui a movimentação.
- `audit_logs` não tem chave estrangeira para `users`, para que o histórico seja independente do cadastro e aceite eventos sem usuário identificado.

O DDL correspondente está em [schema.sql](schema.sql) e a descrição das colunas no [dicionário de dados](dicionario-de-dados.md).
