# Mais Papel API

[![CI](https://github.com/flsouzadev/mais-papel/actions/workflows/ci.yml/badge.svg)](https://github.com/flsouzadev/mais-papel/actions/workflows/ci.yml)

API REST para controle de vendas, produção e envios de uma papelaria — reconstrução em **Java 21 + Spring Boot 4** de um sistema real que nasceu em React + Supabase. O frontend está em [`system-mais-papel-front`](https://github.com/flsouzadev/system-mais-papel-front).

> Projeto de portfólio com uso real: catálogo de produtos, pedidos de clientes com múltiplas compras, pipeline de 5 etapas de envio (Betel, Correios, Retirada Tatuí), comissões, dashboard e relatórios/CSV.

## Demo

> Deploy em preparação — passo a passo em [docs/deploy.md](docs/deploy.md). Após publicar, substitua os links abaixo:

- **Aplicação:** `<URL do frontend>`
- **API:** `<URL do backend>` (health em `/actuator/health`)
- **Conta de demonstração:** `demo@maispapel.local` / `demo12345` (criada com `SPRING_PROFILES_ACTIVE=prod,demo`)

## Screenshots

| Dashboard | Relatórios |
|---|---|
| ![Dashboard](docs/screenshots/02-dashboard.png) | ![Relatórios](docs/screenshots/05-relatorios.png) |

<details>
<summary>Mais telas</summary>

| Login | Clientes |
|---|---|
| ![Login](docs/screenshots/01-login.png) | ![Clientes](docs/screenshots/03-clientes.png) |

| Detalhe do cliente | Produtos |
|---|---|
| ![Detalhe do cliente](docs/screenshots/04-cliente-detalhe.png) | ![Produtos](docs/screenshots/06-produtos.png) |

</details>

## Arquitetura

```mermaid
flowchart LR
    U[Usuário] --> F["Frontend React + Vite<br/>(Vercel / Cloudflare Pages)"]
    F -->|"HTTPS /api/v1<br/>Bearer + cookie httpOnly"| A["API Spring Boot 4<br/>(Render / Docker)"]
    A -->|"JPA + Flyway"| P[("PostgreSQL 16<br/>(Neon Free)")]
    A -.->|opcional| G[Gemini API]
```

- **Monolito modular** em camadas (`controller → service → repository → domain`), sem microsserviços.
- **Schema como código** com Flyway (`V1`–`V6`); Hibernate apenas valida (`ddl-auto=validate`).
- **Multi-tenant** por dono (`owner_id`): toda consulta é filtrada pelo usuário autenticado.
- **Auth**: access token JWT de 15 min em memória + refresh token opaco em cookie `httpOnly` com rotação e detecção de reuso.
- **Frontend desacoplado**: consome o contrato OpenAPI e tem os tipos TypeScript gerados a partir dele.

## Stack

| Camada | Tecnologia |
|---|---|
| Linguagem / runtime | Java 21 (LTS) |
| Framework | Spring Boot 4.1.1 — Web MVC, Data JPA, Security, Validation, Actuator |
| Banco | PostgreSQL 16 + Flyway |
| Documentação | springdoc-openapi (Swagger UI em dev) |
| Testes | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers |
| Infra | Docker multi-stage, Docker Compose, GitHub Actions |
| Deploy | Neon Free (banco), Render Free (API), Vercel/Cloudflare Pages (frontend) |
| Frontend | React 18, TypeScript, Vite, TanStack Query, shadcn/ui, Tailwind |

## Funcionalidades

- **Autenticação e sessão**: cadastro/login, BCrypt, JWT curto, refresh token rotativo em cookie `httpOnly`, logout, `/auth/me`.
- **Produtos**: CRUD completo, paginação, busca por nome e ordenação.
- **Clientes**: CRUD com múltiplas compras, endereço estruturado, histórico preservado por snapshot do produto.
- **Envios**: validação condicional por método — Betel (dia/data), Correios (endereço, frete, dimensões/peso) e Retirada Tatuí.
- **Pipeline de status**: 5 etapas sequenciais com concorrência otimista (`@Version`) e `409` em conflito.
- **Comissões**: 8% sobre o subtotal dos produtos (frete nunca entra na base), centralizada no `CommissionService`.
- **Dashboard**: agregações SQL por método de envio (clientes, pendentes, finalizados, vendas e comissões).
- **Relatórios**: filtro por período (timezone America/Sao_Paulo), resumo financeiro, desempenho por método e CSV gerado no servidor.
- **Segurança**: rate limit por IP, headers de segurança, CORS com credenciais e allowlist, Swagger desabilitado em produção.
- **Observabilidade**: Actuator (`health`, `info`), logs estruturados e respostas `ProblemDetail` (RFC 9457).

## Regras de negócio

- **Finalizado** = as 5 flags verdadeiras (`paymentReceived`, `productReady`, `labelGenerated`, `productPosted`, `trackingFinalized`). O legado era inconsistente (3 flags em algumas telas).
- **Comissão** = `8% × Σ(unitPrice × quantity)`. O frete não faz parte da base. Os rótulos do legado diziam 10% — corrigidos.
- **Pipeline** só aceita prefixos válidos: não é possível pular etapas; o `PATCH /clients/{id}/status` exige a versão atual do cliente.
- **Compras** guardam `productName` e `unitPrice` no momento da compra; excluir o produto mantém o histórico (`productId` vira `null`).
- **Multi-tenant**: um usuário nunca acessa produto, cliente ou relatório de outro (coberto por teste de IDOR).

## Segurança

Revisão completa em [docs/security-review.md](docs/security-review.md) — sem achados críticos/altos em aberto.

- Senhas com BCrypt; access token de 15 min; refresh token opaco (hash SHA-256 no banco) com rotação e revogação em caso de reuso.
- Cookie `refresh_token` com `HttpOnly`, `SameSite` configurável e `Secure` em produção.
- Refresh/logout exigem `X-Requested-With: XMLHttpRequest` (mitigação de CSRF) + CORS restrito.
- Rate limit por IP: login 10/min, cadastro 5/min, refresh 30/min, IA 10/min → `429` com `Retry-After`.
- Segredos apenas em variáveis de ambiente; em `prod` o boot falha se `JWT_SECRET`, `DB_*` ou `APP_CORS_ALLOWED_ORIGINS` faltarem.
- Swagger desabilitado em produção; Actuator expõe apenas `health`/`info`.

## Como rodar localmente

Pré-requisitos: **Java 21**, **Docker**, **Node 20+** (frontend) e Git.

### Backend

```bash
git clone https://github.com/flsouzadev/mais-papel.git
cd mais-papel

docker compose up -d            # Postgres 16 em localhost:5433

cp backend/.env.example backend/.env
# edite backend/.env: JWT_SECRET (>= 32 bytes) e, se quiser, GEMINI_API_KEY
# o banco local tem defaults (DB_URL/DB_USER/DB_PASSWORD)

cd backend
./mvnw spring-boot:run          # http://localhost:8081
```

- Perfil `dev` é o padrão: Flyway aplica V1–V6 e o `DemoDataSeeder` cria `demo@maispapel.local` / `demo12345` com 2 produtos e 1 cliente.
- Swagger UI: <http://localhost:8081/swagger-ui/index.html> · OpenAPI: `/v3/api-docs`.
- Desligar o seed: `SEED_DEMO_DATA=false`.

### Frontend

```bash
git clone https://github.com/flsouzadev/system-mais-papel-front.git
cd system-mais-papel-front
npm install
cp .env.example .env            # VITE_API_URL=http://localhost:8081/api/v1
npm run dev                     # http://localhost:8080
```

Entre com `demo@maispapel.local` / `demo12345` (ou cadastre uma conta).

### Testes

```bash
cd backend
./mvnw verify                   # 16 testes: unitários + integração com Testcontainers
```

Os testes de integração sobem um Postgres 16 real via Testcontainers, aplicam as migrations e exercitam os fluxos com MockMvc (incluindo auth, status, relatórios e isolamento por dono).

## API (resumo)

Base: `/api/v1`. Autenticação: `Authorization: Bearer <access token>` (exceto endpoints públicos de auth).

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth/register`, `/auth/login` | Cadastro/login; retornam access token e definem o cookie de refresh |
| `POST` | `/auth/refresh`, `/auth/logout` | Rotaciona/revoga o refresh token (cookie + `X-Requested-With`) |
| `GET` | `/auth/me` | Usuário autenticado |
| `GET/POST/PUT/DELETE` | `/products`, `/products/{id}` | CRUD, paginação (`page`, `size`, `sort`) e busca (`search`) |
| `GET/POST/PUT/DELETE` | `/clients`, `/clients/{id}` | CRUD com compras, endereço e dados de envio |
| `PATCH` | `/clients/{id}/status` | Pipeline de status com `version` (409/422) |
| `GET` | `/dashboard/summary` | Agregações do dashboard |
| `GET` | `/reports?from=&to=` | Relatório por período |
| `GET` | `/reports/csv?from=&to=` | Exportação CSV no servidor |
| `POST` | `/ai/parse-order` | Interpretação de pedido em texto (opcional, Gemini) |

Erros seguem `application/problem+json` com mensagens em pt-BR (`title`, `detail`, `status`, `instance`, `timestamp`; `errors` por campo em validações).

## Estrutura

```text
backend/
├── src/main/java/br/com/maispapel/api/
│   ├── bootstrap/      # DemoDataSeeder (perfis dev/demo)
│   ├── config/         # segurança, CORS, OpenAPI, rate limit, cookies, beans
│   ├── controller/     # endpoints HTTP
│   ├── domain/         # entidades JPA e enums
│   ├── dto/            # records de request/response
│   ├── exception/      # exceções + ProblemDetail
│   ├── repository/     # Spring Data JPA + projections
│   └── service/        # regras e transações
├── src/main/resources/
│   ├── db/migration/   # V1..V6 (Flyway)
│   ├── application.properties / application-dev / application-prod / application-demo
├── src/test/java/      # unitários + integração (Testcontainers)
├── Dockerfile          # multi-stage (Maven → JRE 21 Alpine, usuário não-root)
└── pom.xml
docker-compose.yml      # Postgres local
docker-compose.prod.yml # API + Postgres (VPS)
render.yaml             # Blueprint Render
scripts/backup.sh       # pg_dump (host ou fallback Docker)
scripts/restore.sh      # pg_restore
docs/                   # spec do legado, stack, revisão de segurança, deploy, screenshots
```

## Deploy

Passo a passo completo em **[docs/deploy.md](docs/deploy.md)**. Resumo:

1. **Neon Free** para o Postgres (connection string pooled para a API, direct para backup).
2. **Render** com o `render.yaml` (Docker) e variáveis `DB_*`, `JWT_SECRET`, `APP_CORS_ALLOWED_ORIGINS`; use `SPRING_PROFILES_ACTIVE=prod,demo` se quiser a conta demo.
3. **Vercel/Cloudflare Pages** para o frontend com `VITE_API_URL=https://<api>/api/v1`.
4. Alternativa em VPS: `docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build` + proxy HTTPS.
5. Backup/restore: `scripts/backup.sh` e `scripts/restore.sh` (testados com restauração real em banco temporário).

CI: GitHub Actions roda `./mvnw verify` (Testcontainers) e valida o build da imagem Docker em pushes para `main`; Dependabot atualiza Maven semanalmente.

## Decisões e trade-offs

- **Monolito modular** e **sem Kafka/MongoDB/microsserviços**: o domínio é pequeno; a profundidade de testes, segurança e modelagem é mais valiosa do que infraestrutura extra.
- **Dois repositórios** (API e frontend): separa o sinal Java/Spring do sinal React e mantém pipelines de deploy independentes; o contrato OpenAPI é a ponte.
- **Comissão em `CommissionService`**: regra de negócio isolada e testada; corrige o bug de comissão do legado (label 10%, código 8% e frete subtraído indevidamente).
- **Snapshots de compra + `ON DELETE SET NULL`**: excluir produto não corrompe o histórico.
- **Optimistic locking no status**: evita perda de atualização quando duas abas editam o mesmo cliente.
- **Rate limit em memória**: suficiente para uma instância; para escalar horizontalmente, trocar por Redis/Bucket4j.
- **Swagger desabilitado em produção**: reduz superfície; o contrato fica versionado no repositório do frontend.

## Próximos passos

- Anexos por cliente (PDF/JPEG) com storage S3-compatible.
- Reset de senha por e-mail.
- Testes de repositório dedicados (`@DataJpaTest`) e cobertura no frontend.
- Code-splitting do bundle do frontend.

---

Feito por [Flavio Lopes](https://github.com/flsouzadev) · Frontend: [`system-mais-papel-front`](https://github.com/flsouzadev/system-mais-papel-front)
