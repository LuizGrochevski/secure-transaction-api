# Manual de uso

O SecureTx é um sistema de demonstração: o dinheiro é fictício. Não use uma senha que você utiliza em outros serviços.

**Endereço publicado:** <https://secure-transaction-api.onrender.com> (plano gratuito: o primeiro acesso pode levar cerca de 1 minuto)

## O que você precisa

- Um navegador atualizado.
- Um aplicativo autenticador no celular (Google Authenticator, Microsoft Authenticator, Authy ou similar).
- Para testar transferências, a chave PIX de outra conta (de um colega ou de uma segunda conta sua).

## 1. Criar a conta

1. Abra o endereço do sistema e clique em **Cadastre-se**.
2. Informe o e-mail, uma senha com pelo menos 12 caracteres e a confirmação.
3. Clique em **Cadastrar**. O painel abre com saldo de R$ 1.000,00.

## 2. Conhecer o painel

- **Saldo disponível** e **Minha chave PIX** ficam no cartão "Minha conta". Use **Copiar** para enviar a chave a quem vai transferir para você.
- **Nova transferência** é o formulário de envio.
- **Extrato** lista o que foi enviado e recebido.

## 3. Ativar a autenticação em dois fatores

1. No cartão "Minha conta", clique em **Ativar agora**.
2. Clique em **Gerar QR Code**.
3. No aplicativo autenticador, adicione uma conta escaneando o QR Code. Se não conseguir, digite a chave mostrada abaixo dele.
4. Digite o código de 6 dígitos e clique em **Ativar MFA**.

Na versão atual não é possível desativar o MFA nem trocar o aplicativo depois de ativado.

## 4. Transferir até R$ 499,99

1. Informe a chave PIX de destino e o valor.
2. Clique em **Transferir**. A confirmação aparece no próprio formulário e o saldo é atualizado.

## 5. Transferir R$ 500,00 ou mais

1. Preencha o formulário e clique em **Transferir**.
2. Na janela de confirmação, digite o código atual do aplicativo.
3. Clique em **Confirmar**.

Se o saldo não for mais suficiente nesse momento, a transferência aparece no extrato como "Falhou".

Se você clicar em **Cancelar**, nada é debitado. A transferência continua no extrato como "Aguardando MFA" e não pode ser retomada pela interface.

## 6. Sair

Clique em **Sair**. A sessão também expira sozinha após 15 minutos; nesse caso é só entrar novamente.

## Problemas comuns

| Problema | O que fazer |
|---|---|
| "E-mail ou senha inválidos" | Confira os dados; não há recuperação de senha |
| "E-mail já cadastrado" | Use a tela de login |
| "Código MFA inválido" | Ative a data e hora automáticas no celular e use o código atual |
| "Chave PIX de destino não encontrada" | Peça a chave novamente e copie sem espaços |
| "Saldo insuficiente" | Informe um valor menor |
| Primeira abertura demorada | Hospedagens gratuitas suspendem o serviço quando ocioso; aguarde e recarregue |
