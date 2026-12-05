# Casos de uso

## Diagrama

O Mermaid não tem um tipo próprio para casos de uso, por isso o diagrama é representado como fluxograma: atores nas bordas, casos de uso em formato arredondado dentro do limite do sistema.

```mermaid
flowchart LR
    visitante["👤 Visitante"]
    cliente["👤 Cliente autenticado"]
    app["📱 Aplicativo autenticador"]

    subgraph sistema["SecureTx"]
        uc01(["UC01 Cadastrar-se"])
        uc02(["UC02 Entrar"])
        uc03(["UC03 Consultar conta"])
        uc04(["UC04 Ativar MFA"])
        uc05(["UC05 Transferir"])
        uc06(["UC06 Confirmar transferência com TOTP"])
        uc07(["UC07 Consultar extrato"])
        uc08(["UC08 Sair"])
        uc09(["UC09 Registrar auditoria"])
    end

    visitante --- uc01
    visitante --- uc02
    cliente --- uc03
    cliente --- uc04
    cliente --- uc05
    cliente --- uc07
    cliente --- uc08
    uc04 --- app
    uc06 --- app

    uc06 -. "extend: valor a partir de R$ 500" .-> uc05
    uc01 -. include .-> uc09
    uc02 -. include .-> uc09
    uc04 -. include .-> uc09
    uc05 -. include .-> uc09
```

## Atores

| Ator | Descrição |
|---|---|
| Visitante | Pessoa sem sessão ativa |
| Cliente autenticado | Pessoa com token JWT válido; herda o acesso às páginas públicas |
| Aplicativo autenticador | Sistema externo (Google Authenticator, Authy etc.) que gera os códigos TOTP |

## Descrição dos casos de uso

### UC01 Cadastrar-se
- **Ator:** visitante
- **Pré-condição:** e-mail ainda não cadastrado
- **Fluxo principal:** informa e-mail, senha e confirmação; o sistema valida, cria o usuário e a conta (saldo de R$ 1.000,00 e chave PIX) e abre o painel já autenticado.
- **Alternativos:** e-mail inválido ou senha curta (mensagem de validação); e-mail já cadastrado (409).
- **Endpoint:** `POST /auth/register`

### UC02 Entrar
- **Ator:** visitante
- **Pré-condição:** cadastro existente
- **Fluxo principal:** informa e-mail e senha; o sistema devolve os tokens e abre o painel.
- **Alternativos:** credenciais incorretas (401, com a mesma mensagem para e-mail inexistente e senha errada).
- **Endpoint:** `POST /auth/login`

### UC03 Consultar conta
- **Ator:** cliente
- **Fluxo principal:** o painel mostra saldo, chave PIX (com botão de copiar) e situação do MFA.
- **Alternativos:** sessão expirada (retorno ao login).
- **Endpoint:** `GET /accounts/me`

### UC04 Ativar MFA
- **Ator:** cliente, com o aplicativo autenticador
- **Pré-condição:** MFA inativo
- **Fluxo principal:** pede o QR Code; escaneia com o aplicativo; digita o código de 6 dígitos; o sistema ativa o MFA.
- **Alternativos:** código errado (400); MFA já ativo (409); ativação sem gerar o segredo antes (409).
- **Endpoints:** `POST /mfa/setup`, `POST /mfa/enable`

### UC05 Transferir
- **Ator:** cliente
- **Pré-condição:** conhecer a chave PIX de destino
- **Fluxo principal:** informa chave e valor; abaixo de R$ 500,00 a transferência é concluída na hora (200).
- **Alternativos:** chave inexistente (404); própria chave ou saldo insuficiente (400); valor alto sem MFA ativo (409); valor alto com MFA ativo (202, segue para o UC06).
- **Endpoint:** `POST /transfers`

### UC06 Confirmar transferência com TOTP
- **Ator:** cliente, com o aplicativo autenticador
- **Pré-condição:** transferência aguardando MFA
- **Fluxo principal:** digita o código atual; o sistema confere o dono e o código, debita a origem e credita o destino.
- **Alternativos:** desafio inexistente (404); desafio de outra pessoa (403); código errado (400, pode tentar de novo); saldo insuficiente no momento da confirmação (400, e a transferência passa a `FAILED`).
- **Endpoint:** `POST /transfers/confirm-mfa`

### UC07 Consultar extrato
- **Ator:** cliente
- **Fluxo principal:** vê data, tipo (enviada ou recebida), chave da outra parte, situação e valor, da mais recente para a mais antiga.
- **Endpoint:** `GET /transfers`

### UC08 Sair
- **Ator:** cliente
- **Fluxo principal:** o navegador apaga o token e volta ao login. Não há chamada à API; o token continua válido até expirar.

### UC09 Registrar auditoria
- **Ator:** o próprio sistema
- **Fluxo principal:** grava usuário, ação, recurso, detalhe, endereço IP e data.
- **Observação:** o registro é gravado na mesma transação da operação. Nas falhas de MFA, no bloqueio por falta de MFA e na falta de saldo na confirmação, a transação é confirmada mesmo com a resposta de erro.
