# Projeto de dados: modelo conceitual

## Entidades

| Entidade | Significado |
|---|---|
| Usuário | Pessoa cadastrada, com credenciais e configuração de MFA |
| Conta | Saldo e chave PIX de um usuário |
| Transferência | Movimentação de um valor entre duas contas |
| Registro de auditoria | Evento de segurança ocorrido no sistema |

## Diagrama entidade-relacionamento

```mermaid
erDiagram
    USUARIO ||--o| CONTA : possui
    CONTA ||--o{ TRANSFERENCIA : envia
    CONTA ||--o{ TRANSFERENCIA : recebe
    USUARIO |o..o{ REGISTRO_AUDITORIA : origina

    USUARIO {
        identificador id
        texto email
        texto senha_cifrada
        texto segredo_mfa
        logico mfa_ativo
        data_hora criado_em
    }
    CONTA {
        identificador id
        decimal saldo
        texto chave_pix
    }
    TRANSFERENCIA {
        identificador id
        decimal valor
        texto situacao
        texto desafio_mfa
        data_hora criado_em
    }
    REGISTRO_AUDITORIA {
        identificador id
        texto acao
        texto recurso
        texto detalhes
        texto endereco_ip
        data_hora criado_em
    }
```

## Cardinalidades

- Um usuário possui no máximo uma conta; toda conta pertence a exatamente um usuário. Pela regra da aplicação, o cadastro cria os dois juntos.
- Uma conta pode enviar e receber várias transferências; cada transferência tem exatamente uma conta de origem e uma de destino.
- Um usuário pode originar vários registros de auditoria. A ligação é apenas lógica (linha tracejada): um registro pode não ter usuário, como na falha de login.
