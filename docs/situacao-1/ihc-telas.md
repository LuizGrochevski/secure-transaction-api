# Interação humano-computador: telas, mensagens e protótipo

A interface fica em `src/main/resources/static/` e é servida pela própria aplicação.

## Mapa de navegação

```mermaid
flowchart LR
    login["index.html<br/>Entrar"] <--> cadastro["cadastro.html<br/>Criar conta"]
    cadastro -- cadastro concluído --> painel["painel.html<br/>Painel"]
    login -- login --> painel
    painel -- Ativar agora --> mfa["mfa.html<br/>Ativar MFA"]
    mfa -- ativado ou voltar --> painel
    painel -- resposta 202 --> modal["Janela de confirmação MFA"]
    modal -- confirmar ou cancelar --> painel
    painel -- Sair ou sessão expirada --> login
```

## Protótipo das telas

### Entrar (`index.html`)

```
┌──────────────────────────────────────┐
│ SecureTx                             │
│ Transferências PIX com autenticação  │
│ em dois fatores.                     │
│ [ área de mensagens ]                │
│ E-mail  [__________________________] │
│ Senha   [__________________________] │
│ [             Entrar               ] │
│   Ainda não tem conta? Cadastre-se   │
└──────────────────────────────────────┘
```

### Criar conta (`cadastro.html`)

```
┌──────────────────────────────────────┐
│ Criar conta                          │
│ Saldo de demonstração de R$ 1.000,00 │
│ E-mail           [_________________] │
│ Senha            [_________________] │
│   Mínimo de 12 caracteres.           │
│ Confirme a senha [_________________] │
│ [            Cadastrar             ] │
│        Já tem conta? Entrar          │
└──────────────────────────────────────┘
```

### Painel (`painel.html`)

```
┌ SecureTx ───────────────────────── e-mail  [Sair] ┐
│ ┌ Minha conta ─────────┐ ┌ Nova transferência ──┐ │
│ │ SALDO DISPONÍVEL     │ │ Chave PIX [________] │ │
│ │ R$ 1.000,00          │ │ Valor (R$)[________] │ │
│ │ MINHA CHAVE PIX      │ │ Aviso do limite MFA  │ │
│ │ 1a2b3c4d  [Copiar]   │ │ [    Transferir    ] │ │
│ │ MFA: (Inativo) Ativar│ │                      │ │
│ └──────────────────────┘ └──────────────────────┘ │
│ ┌ Extrato ──────────────────────────────────────┐ │
│ │ Data | Tipo | Chave da outra parte | Situação │ │
│ │                                      | Valor  │ │
│ └───────────────────────────────────────────────┘ │
└───────────────────────────────────────────────────┘
```

### Ativar MFA (`mfa.html`)

```
┌──────────────────────────────────────┐
│ Autenticação em dois fatores         │
│ 1. Instale um app autenticador       │
│ 2. Gere e escaneie o QR Code         │
│ 3. Digite o código de 6 dígitos      │
│ [          Gerar QR Code           ] │
│ ── depois de gerar ──                │
│            [ QR CODE ]               │
│ Chave para digitação manual          │
│ Código do app      [ _ _ _ _ _ _ ]   │
│ [            Ativar MFA            ] │
└──────────────────────────────────────┘
```

### Janela de confirmação

```
┌ Confirme a transferência ────────────┐
│ Transferência de R$ 600,00 para a    │
│ chave 1a2b3c4d.                      │
│ Código de 6 dígitos  [ _ _ _ _ _ _ ] │
│              [Cancelar] [Confirmar]  │
└──────────────────────────────────────┘
```

## Mensagens exibidas

| Situação | Mensagem |
|---|---|
| Campos de login vazios | Preencha e-mail e senha. |
| Credenciais incorretas | E-mail ou senha inválidos |
| E-mail inválido no cadastro | Informe um e-mail válido. |
| Senha curta | A senha deve ter pelo menos 12 caracteres. |
| Confirmação diferente | As senhas não conferem. |
| E-mail repetido | E-mail já cadastrado |
| Conta criada | Conta criada! Ative o MFA para poder fazer transferências a partir de R$ 500,00. |
| Chave não informada | Informe a chave PIX de destino. |
| Valor inválido | Informe um valor maior que zero, com até 2 casas decimais. |
| Chave inexistente | Chave PIX de destino não encontrada |
| Própria chave | Não é possível transferir para a própria conta |
| Saldo insuficiente | Saldo insuficiente |
| Valor alto sem MFA | Ative o MFA para transferências a partir de R$ 500,00. Use o link "Ativar agora" no cartão da sua conta. |
| Transferência concluída | Transferência de *valor* concluída. |
| Código com formato errado | O código deve ter exatamente 6 dígitos. |
| Código incorreto | Código MFA inválido (na ativação, com a orientação de conferir o relógio do celular) |
| Confirmação cancelada | Transferência não confirmada. Nenhum valor foi debitado. |
| MFA ativado | MFA ativado! Redirecionando para o painel... |
| Sessão expirada | Sua sessão expirou. Entre novamente. |
| Saída | Você saiu da sua conta. |
| Servidor fora do ar | Não foi possível conectar ao servidor. Verifique sua conexão. |

## Decisões de usabilidade e acessibilidade

- **Visibilidade do estado:** durante cada ação o botão é desabilitado e troca o texto (por exemplo, "Entrando...").
- **Prevenção de erros:** o navegador valida os campos antes do envio; a API valida de novo.
- **Reconhecimento de erros:** mensagens em português, junto ao formulário, com cores distintas para erro, sucesso e informação.
- **Controle do usuário:** a confirmação pode ser cancelada pelo botão ou pela tecla Esc.
- **Acessibilidade:** campos com rótulo, mensagens em região `aria-live`, idioma `pt-BR` declarado e janela de confirmação com o elemento nativo `dialog`.
- **Telas pequenas:** os cartões se reorganizam em uma coluna e o extrato tem rolagem horizontal.
