# Escopo do projeto

**Projeto:** SecureTx (Secure Transaction API)
**Autor:** Luiz Felipe Grochevski
**Disciplina:** Projeto Integrador Transdisciplinar em Engenharia de Software II

## Sobre este planejamento

O projeto não teve uma entrega anterior no Projeto Integrador I. Por isso este planejamento foi elaborado agora, como definição de um escopo novo, tendo como ponto de partida um repositório que já continha a base da API de autenticação e transferências.

## Problema

Em um sistema de pagamentos instantâneos, quem obtém a senha ou o token de sessão de uma pessoa consegue movimentar o dinheiro dela. Além disso, APIs que confiam nos identificadores enviados pelo cliente permitem que um usuário opere sobre recursos de outro, falha conhecida como IDOR (*Insecure Direct Object Reference*).

## Ideia da solução

Uma aplicação web de transferências no estilo PIX em que a segurança faz parte do fluxo principal:

- transferências a partir de R$ 500,00 só são executadas depois da confirmação por um código temporário (TOTP) gerado no celular;
- a identidade do usuário vem sempre do token assinado, nunca de um identificador enviado na requisição;
- ações relevantes são gravadas em um registro de auditoria.

O sistema é educacional: o dinheiro é fictício e não há ligação com o Sistema de Pagamentos Brasileiro.

## Objetivo geral

Entregar uma aplicação web funcional, testada e documentada, que permita criar uma conta, ativar a autenticação em dois fatores, transferir valores entre contas e consultar o extrato.

## Público-alvo

Pessoas usuárias de internet banking, representadas na validação por cinco testadores, e o avaliador da disciplina.

## Requisitos funcionais

| Código | Requisito |
|---|---|
| RF01 | Cadastrar usuário com e-mail e senha, criando uma conta com saldo inicial de R$ 1.000,00 e uma chave PIX aleatória de 8 caracteres |
| RF02 | Autenticar usuário e emitir tokens JWT |
| RF03 | Consultar os dados da própria conta: e-mail, chave PIX, saldo e situação do MFA |
| RF04 | Gerar o segredo TOTP e exibi-lo como QR Code |
| RF05 | Ativar o MFA mediante um código válido |
| RF06 | Transferir valores para outra conta informando a chave PIX |
| RF07 | Exigir confirmação por TOTP em transferências a partir de R$ 500,00 |
| RF08 | Consultar o extrato das transferências enviadas e recebidas |
| RF09 | Encerrar a sessão no navegador |
| RF10 | Registrar eventos de segurança em um log de auditoria |

## Requisitos não funcionais

| Código | Requisito |
|---|---|
| RNF01 | Senhas armazenadas somente como hash BCrypt (custo 12) |
| RNF02 | Token de acesso com validade de 15 minutos |
| RNF03 | Erros da API em formato JSON único (`status`, `message`, `timestamp`), com mensagens em português |
| RNF04 | Interface web em HTML, CSS e JavaScript puro, utilizável em telas pequenas |
| RNF05 | Back-end em Java 21 com Spring Boot, organizado no padrão MVC |
| RNF06 | PostgreSQL em produção; H2 em memória apenas para desenvolvimento e testes |
| RNF07 | Nenhum segredo de produção no repositório; configuração por variáveis de ambiente |
| RNF08 | Testes automatizados executados a cada envio ao GitHub (integração contínua) |

## Regras de negócio

| Código | Regra |
|---|---|
| RN01 | O e-mail é único no sistema |
| RN02 | A senha tem de 12 a 128 caracteres |
| RN03 | O valor transferido é de no mínimo R$ 0,01, com até 2 casas decimais |
| RN04 | Não é permitido transferir para a própria conta |
| RN05 | O saldo precisa cobrir o valor, tanto no pedido quanto na confirmação |
| RN06 | Valor a partir de R$ 500,00 exige MFA ativado e confirmação por código |
| RN07 | Somente o dono da transferência pendente pode confirmá-la |
| RN08 | Com o MFA ativo, o segredo não pode ser gerado novamente |

## Fora do escopo

Integração bancária real, outros tipos de chave PIX (CPF, telefone, e-mail), renovação de sessão pelo refresh token, recuperação de senha, desativação do MFA, cancelamento e expiração de transferências pendentes, limite de requisições por usuário (*rate limit*) e área administrativa para o log de auditoria.
