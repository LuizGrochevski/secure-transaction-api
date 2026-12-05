# Como rodar

## Requisitos

- JDK 21
- Git
- Não é preciso instalar o Maven: o repositório inclui o Maven Wrapper (`./mvnw`, ou `mvnw.cmd` no Windows)

## Desenvolvimento (banco H2 em memória)

```bash
git clone https://github.com/LuizGrochevski/secure-transaction-api.git
cd secure-transaction-api
./mvnw spring-boot:run
```

- Aplicação: <http://localhost:8080>
- Swagger UI: <http://localhost:8080/swagger-ui.html>

Os dados são apagados quando a aplicação é encerrada.

## Testes

```bash
./mvnw test
```

Os relatórios ficam em `target/surefire-reports/`.

## Produção (PostgreSQL)

O perfil `prod` (`application-prod.yml`) lê a configuração do ambiente:

| Variável | Obrigatória | Descrição |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Sim | `prod` (já definido na imagem Docker) |
| `DATABASE_URL` | Sim | Formato JDBC: `jdbc:postgresql://host:porta/banco` |
| `DB_USER` | Sim | Usuário do banco |
| `DB_PASSWORD` | Sim | Senha do banco |
| `JWT_SECRET` | Sim | Chave de assinatura com pelo menos 32 bytes |
| `PORT` | Não | Porta HTTP (padrão 8080) |
| `DB_POOL_SIZE` | Não | Tamanho do pool de conexões (padrão 5) |
| `DDL_AUTO` | Não | Estratégia do Hibernate (padrão `update`; use `validate` se criar o banco com o `schema.sql`) |

### Com Docker ou Podman

```bash
docker build -t securetx .
docker run -p 8080:8080 \
  -e DATABASE_URL="jdbc:postgresql://<host>:5432/<banco>" \
  -e DB_USER="<usuario>" \
  -e DB_PASSWORD="<senha>" \
  -e JWT_SECRET="<chave-aleatoria-longa>" \
  securetx
```

Uma chave pode ser gerada com `openssl rand -hex 32`.

### Criação manual do banco

```bash
psql -h <host> -U <usuario> -d <banco> -f docs/situacao-1/schema.sql
```

## Publicação em um serviço como o Render

1. Criar um banco PostgreSQL no provedor.
2. Criar um *Web Service* a partir do repositório, usando o `Dockerfile`.
3. Definir as variáveis da tabela acima. A URL fornecida pelo provedor costuma vir como `postgres://...` e precisa ser reescrita no formato JDBC, com usuário e senha nas variáveis próprias.
4. Fazer o deploy e abrir o endereço gerado.

## Integração contínua

O arquivo `.github/workflows/ci.yml` executa, a cada envio à branch `main` e em *pull requests*: Checkstyle, compilação, testes, SpotBugs e empacotamento. Checkstyle e SpotBugs estão configurados para relatar sem interromper o build por violações.
