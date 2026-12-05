# Dicionário de dados

SGBD de produção: PostgreSQL 16. DDL completo em [schema.sql](schema.sql).

## users

| Coluna | Tipo | Nulo | Chave | Descrição | Regra de domínio |
|---|---|---|---|---|---|
| id | BIGINT (identity) | Não | PK | Identificador do usuário | Gerado pelo banco |
| email | VARCHAR(255) | Não | UK | E-mail usado no login | Formato de e-mail válido; único |
| password_hash | VARCHAR(255) | Não | | Hash da senha | BCrypt, custo 12; a senha original (12 a 128 caracteres) não é armazenada |
| mfa_secret | VARCHAR(255) | Sim | | Segredo TOTP em Base32 | Nulo até a chamada de `/mfa/setup`; armazenado sem criptografia |
| mfa_enabled | BOOLEAN | Não | | Indica se o MFA está ativo | Falso no cadastro; verdadeiro após um código válido em `/mfa/enable` |
| created_at | TIMESTAMP(6) WITH TIME ZONE | Não | | Momento do cadastro | Preenchido pela aplicação |

## accounts

| Coluna | Tipo | Nulo | Chave | Descrição | Regra de domínio |
|---|---|---|---|---|---|
| id | BIGINT (identity) | Não | PK | Identificador da conta | Gerado pelo banco |
| user_id | BIGINT | Não | FK, UK | Titular da conta | Referencia `users.id`; uma conta por usuário |
| balance | NUMERIC(19,2) | Não | | Saldo em reais | Inicia em 1000,00; a aplicação recusa transferência acima do saldo |
| pix_key | VARCHAR(20) | Não | UK | Chave PIX de recebimento | 8 caracteres hexadecimais extraídos de um UUID aleatório |

## transfers

| Coluna | Tipo | Nulo | Chave | Descrição | Regra de domínio |
|---|---|---|---|---|---|
| id | BIGINT (identity) | Não | PK | Identificador da transferência | Gerado pelo banco |
| from_account_id | BIGINT | Não | FK | Conta de origem | Referencia `accounts.id`; deve ser do usuário autenticado |
| to_account_id | BIGINT | Não | FK | Conta de destino | Referencia `accounts.id`; diferente da origem |
| amount | NUMERIC(19,2) | Não | | Valor em reais | Mínimo 0,01; até 15 dígitos inteiros e 2 decimais na entrada da API |
| status | VARCHAR(255) | Não | | Situação | `PENDING_MFA`, `COMPLETED`, `FAILED` ou `CANCELLED` (restrição `CHECK`). Na versão atual só `PENDING_MFA` e `COMPLETED` chegam a ser gravados |
| challenge_id | VARCHAR(255) | Sim | | Identificador do desafio MFA | UUID enquanto pendente; nulo nas demais situações |
| created_at | TIMESTAMP(6) WITH TIME ZONE | Não | | Momento do pedido | Preenchido pela aplicação; ordena o extrato |

## audit_logs

| Coluna | Tipo | Nulo | Chave | Descrição | Regra de domínio |
|---|---|---|---|---|---|
| id | BIGINT (identity) | Não | PK | Identificador do registro | Gerado pelo banco |
| user_id | BIGINT | Sim | | Usuário relacionado | Referência lógica a `users.id`; nulo em `LOGIN_FAILED` |
| action | VARCHAR(255) | Sim | | Código do evento | Ver tabela abaixo |
| resource | VARCHAR(255) | Sim | | Tipo de recurso | `user` ou `transfer` |
| details | VARCHAR(255) | Sim | | Complemento | E-mail, identificador da transferência, `challengeId` ou nulo |
| ip_address | VARCHAR(255) | Sim | | Origem da requisição | Em produção considera o cabeçalho `X-Forwarded-For` |
| created_at | TIMESTAMP(6) WITH TIME ZONE | Não | | Momento do evento | A aplicação não atualiza registros existentes |

### Valores de `action`

| Ação | Quando ocorre | Persistida hoje? |
|---|---|---|
| REGISTER | Cadastro concluído | Sim |
| LOGIN | Login bem-sucedido | Sim |
| LOGIN_FAILED | Senha errada em e-mail existente | Sim |
| MFA_SETUP | Segredo TOTP gerado | Sim |
| MFA_ENABLED | MFA ativado | Sim |
| TRANSFER_PENDING_MFA | Transferência aguardando código | Sim |
| TRANSFER_COMPLETED | Transferência concluída | Sim |
| MFA_ENABLE_FAILED | Código errado na ativação | Não (transação revertida) |
| MFA_FAILED | Código errado na confirmação | Não (transação revertida) |
| TRANSFER_BLOCKED_NO_MFA | Valor alto sem MFA | Não (transação revertida) |
