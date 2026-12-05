# Diagramas de atividades

## Realizar transferência

```mermaid
flowchart TD
    inicio((Início)) --> dados[Informar chave PIX e valor]
    dados --> formato{Dados válidos?}
    formato -- não --> eValid[/Mostrar erro de validação/]
    formato -- sim --> destino{Chave de destino existe?}
    destino -- não --> e404[/404 chave não encontrada/]
    destino -- sim --> propria{É a própria conta?}
    propria -- sim --> e400a[/400 transferência para si mesmo/]
    propria -- não --> saldo{Saldo suficiente?}
    saldo -- não --> e400b[/400 saldo insuficiente/]
    saldo -- sim --> limite{Valor a partir de R$ 500?}
    limite -- não --> executar[Debitar origem e creditar destino]
    limite -- sim --> mfa{MFA ativo?}
    mfa -- não --> e409[/409 ativar o MFA/]
    mfa -- sim --> pendente[Gravar como PENDING_MFA]
    pendente --> codigo[Digitar código TOTP]
    codigo --> desistiu{Cancelou?}
    desistiu -- sim --> aberta[/Nada é debitado; permanece pendente/]
    desistiu -- não --> confere{Código válido?}
    confere -- não --> codigo
    confere -- sim --> saldo2{Saldo ainda suficiente?}
    saldo2 -- não --> e400c[/Marcar FAILED e responder 400/]
    saldo2 -- sim --> executar
    executar --> concluida[Marcar COMPLETED e auditar]
    concluida --> mostrar[/Atualizar saldo e extrato/]
    mostrar --> fim((Fim))
    eValid --> fim
    e404 --> fim
    e400a --> fim
    e400b --> fim
    e400c --> fim
    e409 --> fim
    aberta --> fim
```

## Ativar o MFA

```mermaid
flowchart TD
    inicio((Início)) --> abrir[Abrir a página de MFA]
    abrir --> ativo{MFA já ativo?}
    ativo -- sim --> aviso[/Informar que já está ativo/]
    ativo -- não --> gerar[Gerar segredo e QR Code]
    gerar --> escanear[Escanear no aplicativo autenticador]
    escanear --> digitar[Digitar o código de 6 dígitos]
    digitar --> valido{Código válido?}
    valido -- não --> erro[/400 código inválido/]
    erro --> digitar
    valido -- sim --> ativar[Marcar mfaEnabled como verdadeiro]
    ativar --> painel[/Voltar ao painel/]
    painel --> fim((Fim))
    aviso --> fim
```
