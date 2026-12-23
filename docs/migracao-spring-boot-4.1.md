# Migração: Spring Boot 3.3.2 → 4.1.4

> Status: código migrado; aguardando a execução do CI (62 testes esperados: 59 + 3 novos).

## Por quê

- A linha 3.3 perdeu o suporte aberto em 30/06/2025.
- Parar na 3.5 não resolve: o suporte aberto acabou em 30/06/2026. Correções posteriores para o Spring Framework 6.2, como a da CVE-2026-123897, só saem no suporte pago.
- A 4.0 perde o suporte aberto em 31/12/2026. A 4.1 vai até 31/07/2027.

## Versões

| Componente | Antes | Depois |
|---|---|---|
| Spring Boot | 3.3.2 | 4.1.4 |
| Spring Framework | 6.1.11 | 7.0.12 |
| Spring Security | 6.3.1 | 7.1.4 |
| Tomcat embutido | 10.1.26 | 11.0.30 |
| Hibernate | 6.5.2 | 7.4.18 |
| Jackson | 2.17.2 | 3.1.9 |
| Driver PostgreSQL | 42.7.3 | 42.7.15 |
| springdoc-openapi | 2.6.0 | 3.2.0 |

## CVEs analisadas

### Atingiam este projeto

| CVE | Componente | Análise |
|---|---|---|
| [CVE-2025-22228](https://spring.io/security/cve-2025-22228) (alta) | Spring Security 6.3.0–6.3.7 | O `BCryptPasswordEncoder` ignorava tudo após 72 bytes. O cadastro aceitava até 128 caracteres, então duas senhas longas com o mesmo começo eram equivalentes. |
| [CVE-2025-48988 e CVE-2025-48976](https://tomcat.apache.org/security-10.html) (importantes) | Tomcat, corrigidas na 10.1.42 | Negação de serviço por requisição multipart com muitas partes. A API não recebe arquivos, mas o multipart vem ligado por padrão e `/auth/**` é público. Exposição deduzida da configuração, não explorada em teste. |

### Presentes na versão antiga, mas fora do alcance deste projeto

| CVE | Por que não se aplica |
|---|---|
| CVE-2025-24813 (Tomcat) | Exige escrita habilitada no Default Servlet. |
| CVE-2025-48989, CVE-2025-53506 (Tomcat) | Exigem HTTP/2, que não está habilitado. |
| CVE-2026-123897 (Spring Framework) | Exige `DataBinder` com acesso direto a campos. |
| CVE-2026-123889 (Spring Framework) | Exige `AbstractPdfStamperView`. |
| CVE-2026-123896 (Spring Framework) | Exige FreeMarker. |

Esta lista não é exaustiva. Para a lista completa, rode um scanner de dependências (SCA) antes e depois.

## Correção além do upgrade

Atualizar a biblioteca impede novos hashes de senhas acima de 72 bytes, mas a validação da API ainda prometia 128 caracteres. Mudanças:

- `@Size(max = 72)` no cadastro;
- checagem em **bytes** no `AuthService`, porque `ç` ocupa 2 bytes em UTF-8;
- três testes: 72 bytes aceitos, 73 caracteres recusados, 40 caracteres com 80 bytes recusados.

**Risco residual:** na conferência de login, o Spring Security 7.1.4 continua aceitando senhas acima de 72 bytes, para não bloquear hashes antigos. Contas criadas antes com senha longa devem trocá-la.

## Mudanças de código

- `spring-boot-starter-web` → `spring-boot-starter-webmvc`
- Starters de teste por tecnologia: `webmvc-test` e `security-test`
- Console H2 agora é módulo próprio: `spring-boot-h2console`
- Jackson 3: `com.fasterxml.jackson.databind` → `tools.jackson.databind`; `asText()` → `asString()`
- `@AutoConfigureMockMvc` mudou de pacote
- Testcontainers 2: artefatos com prefixo `testcontainers-`

## Antes do deploy

1. CI verde no pull request.
2. Backup do Postgres: o Hibernate mudou de versão maior e a produção usa `ddl-auto: update` por padrão.
3. Teste manual: cadastro, login, MFA, transferência e `/swagger-ui.html`.
