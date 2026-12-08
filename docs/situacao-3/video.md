# Vídeo de demonstração

Vídeo: https://youtu.be/NhrSL6uHomQ

**Duração:** 7min19s  
**Data da gravação:** 07/12/2026  
**Gravação:** no celular, com narração do autor

## Roteiro

- [x] Criação de conta
- [x] Ativação do MFA
- [x] Transferência de R$ 100,00, sem MFA
- [x] Transferência de R$ 600,00, confirmada com o código do autenticador
- [x] Login na conta do recebedor
- [x] Extrato mostrando o crédito só depois da confirmação
- [ ] Tentativa de IDOR barrada (não mostrada no vídeo; coberta por `TransferSecurityTest.confirmMfaWithWrongUserIsForbidden`)
- [ ] Testes automatizados passando (não mostrados no vídeo; ver [plano de testes](plano-de-testes.md))

## Testes com usuários

[Laudos de teste](avaliacoes/Laudos-de-Teste-PIT-II.pdf)
