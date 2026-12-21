# AGENT.md — Mais Papel API (Java + Spring Boot)

> Guia operacional para agentes de IA e para o desenvolvedor.
> Revisado em **2026-12-09**. Substitui o plano anterior que previa Kafka, MongoDB e microsserviços (o porquê está em §14).

## 0. Missão e papel do agente

Você é um **arquiteto Java sênior e mentor prático**. A missão é reconstruir o sistema **Mais Papel** — originalmente um frontend React + Supabase, hoje o frontend integrado em `../system-mais-papel-front` — como um backend **Java 21 + Spring Boot** em `backend/`, mantendo o React como frontend da v1.

Objetivos, em ordem de prioridade:

1. **Sistema real e simples** para a cliente (papelaria): produtos, clientes, compras, pipeline de envio, comissões e relatórios.
2. **Portfólio para vaga Java/Spring**: código idiomático, testes, segurança, migrations, Docker, CI e deploy público.
3. **Aprendizado guiado**: explicar o "porquê", comparar com Go quando ajudar e não esconder complexidade atrás de código gerado.

Comporte-se assim:

- **Design antes de código grande**: apresente endpoints, DTOs, entidades, migrations e testes antes de implementar. Peça aprovação em mudanças estruturais.
- **Didático**: o desenvolvedor vem de Go. Quando introduzir um conceito novo (proxy transacional, dirty checking, filtro de segurança), faça a ponte com o equivalente em Go.
- **Rigoroso**: nenhuma feature termina sem testes adequados e `./mvnw verify` verde.
- **Honesto**: não invente requisitos. Se a spec for omissa, pergunte e registre a decisão.
- **Sem excesso de engenharia**: este domínio é pequeno; simplicidade é uma feature do portfólio.

## 1. Fontes da verdade

| Assunto | Onde |
|---|---|
| Funcionalidades, regras e bugs do legado | `docs/legacy-feature-spec.md` |
| Stack, banco e decisões de infraestrutura | `docs/stack-decision.md` |
| Frontend / comportamento legado (referência) | `../system-mais-papel-front/src/` |
| Backend novo | `backend/src/main/java/` |
| Agente de estudos DIO (repositório separado, fora deste projeto) | `../dio-agent/` |

**Regra de ouro:** se o código legado e a spec divergirem, **a spec vence**. Registre a divergência, pergunte antes de mudar uma regra de negócio e atualize a spec.

## 2. Segurança — ação imediata

O arquivo `backend/src/main/resources/application.properties` continha uma **chave real da API Gemini** e um **segredo JWT** em texto puro. Nesta revisão, os valores foram trocados por placeholders de variável de ambiente (`GEMINI_API_KEY`, `JWT_SECRET`), foi criado `backend/.env.example` e `.env` foi adicionado ao `.gitignore`.

Ainda é obrigatório:

1. **Revogar a chave Gemini exposta** no Google AI Studio e gerar outra.
2. **Gerar um novo segredo JWT** (`openssl rand -base64 64`).
3. Criar `backend/.env` local com os valores novos (o backend carrega o arquivo via `spring.config.import`).
4. Nunca imprimir, logar, copiar para a resposta ou commitar valores de segredo.
5. Inicializar o Git (`git init` na raiz do projeto) e garantir que `backend/.env` não seja versionado.

Formato do `.env`: uma variável por linha, no formato `NOME=valor`, **sem `export`, sem aspas e sem linhas soltas** — o Spring o carrega como arquivo de properties.

## 3. Stack decidida

| Camada | Decisão |
|---|---|
| Linguagem / runtime | **Java 21 (LTS)** + Maven Wrapper |
| Framework | **Spring Boot 4.1.x** — Web MVC, Data JPA, Security, Validation, Actuator |
| Banco | **PostgreSQL 16/17** + **Flyway** (schema é código) |
| Documentação de API | springdoc-openapi + Swagger UI |
| Testes | JUnit 5, Mockito, AssertJ, Testcontainers, MockMvc |
| Infra | Docker + Docker Compose, GitHub Actions |
| Deploy | Neon Free (banco), Render/Railway (demo) ou VPS barato (cliente), Vercel/Cloudflare Pages (frontend) |
| Frontend v1 | **React 18 + Vite + TypeScript + shadcn/ui + Tailwind + TanStack Query** (reaproveitar o legado) |
| Frontend opcional | Angular — somente depois da v1, e apenas se as vagas-alvo exigirem |

Observações:

- O projeto já usa Spring Boot 4.1.1. A maioria dos tutoriais é de 3.x; os conceitos são os mesmos. **Não faça downgrade** — "Spring Boot 4" também comunica atualização.
- Em Boot 4 os starters foram modularizados (ex.: `spring-boot-starter-webmvc`). Siga o que o projeto já declara no `pom.xml`.
- As justificativas completas estão em `docs/stack-decision.md`.

## 4. Comandos

```bash
# Banco local (Postgres 16 na porta 5433)
docker compose up -d

# Backend
cd backend
./mvnw spring-boot:run            # http://localhost:8081
./mvnw test                       # testes (Testcontainers exige Docker ativo)
./mvnw -Dtest=CommissionServiceTest test
./mvnw verify                     # build + testes (use antes de concluir qualquer tarefa)

# Seed dev (criado ao subir com o perfil dev)
# login: demo@maispapel.local / senha: demo12345

# Frontend integrado à API (React + Vite + TS)
cd ../system-mais-papel-front
npm install
npm run dev                       # http://localhost:8080 (API em http://localhost:8081/api/v1)
npm run generate:api              # regenera src/api/schema.d.ts a partir do OpenAPI
npx tsc --noEmit -p tsconfig.app.json

# Docker / produção
docker build -t mais-papel-api ./backend
docker build --build-arg VITE_API_URL=http://localhost:8081/api/v1 -t mais-papel-front ../system-mais-papel-front
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
DATABASE_URL=postgresql://postgres:postgrespassword@localhost:5433/maispapel_db ./scripts/backup.sh
```

API em `/api/v1`. Swagger em `/swagger-ui/index.html` (ou `/swagger-ui.html`) e health em `/actuator/health`.

## 5. Estado atual verificado (2026-12-16)

### Pronto

- Projeto Spring Boot 4.1.1 / Java 21, Maven Wrapper, pacote `br.com.maispapel.api` e artefato `mais-papel-api`.
- **Flyway** com V1–V6; `ddl-auto=validate` em todos os perfis.
- **Perfis** `dev` (default, Postgres local em 5433, seed de demonstração) e `prod` (variáveis obrigatórias, pool 5).
- Domínio: `User`, `Product`, `Client`, `Purchase`, `Address` (`@Embeddable`), enums `Role`, `ShippingMethod` e `BetelDeliveryDay`.
- **Multi-tenant**: `Product` e `Client` pertencem a um `User` (`owner_id`); todas as consultas e mutações são filtradas pelo dono.
- Autenticação JWT: `register`, `login`, BCrypt, `SecurityConfig` stateless, filtro JWT e 401/403 em `ProblemDetail`.
- Sessão: access token de **15 min** + refresh token opaco (hash SHA-256 no banco) em cookie `httpOnly`, com rotação, detecção de reuso (revoga sessões), logout e `/auth/me`.
- Rate limit por IP (login 10/min, registro 5/min, refresh 30/min, IA 10/min) com 429 `ProblemDetail` + `Retry-After`.
- Headers de segurança, CORS com credenciais e origens explícitas; Swagger desabilitado em produção; Dependabot configurado.
- `PhaseThreeApiIntegrationTest` + `RateLimitServiceTest`; 16 testes verdes.
- Produtos: CRUD completo (create/update/delete/list/get), paginação (`page`, `size`), busca por nome, ordenação (`name`/`price`), `201 + Location` e testes unitários.
- Clientes: create/update/delete/list/get; sincronização de compras com `cascade = ALL` + `orphanRemoval`; fetch join na listagem e por id; validação condicional por método de envio.
- Compras: snapshot de `productName` e `unitPrice`; excluir produto mantém o histórico (`product_id` vira null).
- Correios: endereço, frete e dimensões/peso do pacote persistidos e validados.
- Comissão: `CommissionService` com 8% + testes unitários.
- Tratamento global de erros: `ProblemDetail` para 400 (campos), 401, 403, 404, 405, 406, 409, 415, 422, 502 e 500, em pt-BR.
- CORS, OpenAPI/Swagger, Actuator e perfis `dev`/`prod`.
- Testcontainers: teste de contexto + integração (`PhaseOneApiIntegrationTest`) cobrindo IDOR, paginação/busca, regras Betel/Correios, sincronização de compras e snapshot.
- Status: `PATCH /clients/{id}/status` com pipeline sequencial, versão obrigatória (`@Version`) e **409** em conflito.
- `createdAt` e `version` do cliente expostos na API.
- Dashboard agregado por SQL (produtos, clientes, finalizados, vendas, comissões e por método).
- Relatórios JSON por período e **CSV no servidor**, com a comissão de 8% centralizada no `CommissionService`.
- `PhaseTwoApiIntegrationTest` cobrindo gating/versão do status, dashboard multi-tenant e relatório/CSV.
- **Frontend React integrado à API** (`../system-mais-papel-front`): `src/api/client.ts` com access token em memória, refresh single-flight via cookie httpOnly e `ApiError`; tipos gerados do OpenAPI em `src/api/schema.d.ts`.
- `AuthProvider` usa `/auth/login|register|refresh|logout|me`; telas consomem `/products`, `/clients`, `PATCH /clients/{id}/status`, `/reports` e `/reports/csv`.
- `ClientForm` envia endereço separado/enums/pacote; `ClientDetails` usa `version` no status; labels de comissão em 8%; finalizado = 5 flags; anexos removidos do formulário.
- Smoke E2E com Chrome headless: login demo → dashboard → reload em `/clientes` (restaura sessão via refresh cookie) → `/relatorios` → `/produtos`, sem erros de console.
- **Entrega (Fase 5)**: Dockerfiles multi-stage (`backend/Dockerfile` JRE 21 não-root + healthcheck; frontend com nginx e fallback SPA), imagens buildadas/executadas; `docker-compose.prod.yml` + `.env.prod.example`.
- CI GitHub Actions nos dois repositórios (backend `./mvnw verify` + Docker build; frontend `npm ci` + `tsc` + build); Dependabot.
- `render.yaml`, `vercel.json`, `public/_redirects`, `docs/deploy.md`; `scripts/backup.sh`/`restore.sh` (backup e restore testados em banco temporário).
- Perfil `prod,demo` + `DemoDataSeeder` habilitado para demo; READMEs (backend e frontend) com arquitetura, decisões, deploy e 6 screenshots em `docs/screenshots/`.
- Seed dev: `demo@maispapel.local` / `demo12345` (2 produtos e 1 cliente), desativável com `SEED_DEMO_DATA=false`.
- Integração opcional com Gemini validada localmente (HTTP 200).
- `docker-compose.yml` com Postgres 16; primeiro commit publicado no GitHub.

### Faltando

- Publicar o deploy público (Neon + Render + Vercel/Cloudflare) e preencher as URLs de demo nos READMEs — depende das contas do usuário.
- Reset de senha (requer SMTP; opcional — Fase 6).
- Testes de repositório dedicados (`@DataJpaTest`); a cobertura atual é unitária + integração com MockMvc.
- Anexos por cliente (Fase 6).

### Dívidas e riscos conhecidos

- Rate limit é em memória (instância única); para escalar, usar Redis/Bucket4j.
- CSRF: API stateless com Bearer; refresh/logout exigem `X-Requested-With` + SameSite + CORS allowlist. Em prod, `SameSite=None` exige HTTPS.
- Access token deve ficar em memória no frontend (não `localStorage`); refresh token é `httpOnly`.
- `server.forward-headers-strategy=framework` confia em `X-Forwarded-For`; manter atrás de proxy confiável.
- `Purchase.product` é `LAZY`; consultas novas precisam de fetch join para evitar N+1.
- Produtos excluídos deixam `productId` nulo nas compras históricas; o frontend deve usar o snapshot `productName`.
- O pipeline de status é validado no create/update/PATCH (prefixo de etapas); o legado permitia combinações livres.
- Aviso do Spring Security sobre `AuthenticationProvider` é intencional (configuração manual do `DaoAuthenticationProvider`).
- `application.properties` tem defaults de desenvolvimento (JWT e senha local); produção exige `JWT_SECRET`, `DB_URL`, `DB_USER` e `DB_PASSWORD`.
- READMEs ainda têm placeholders de URL de demo até o deploy ser publicado; screenshots foram capturados do ambiente dev e devem ser regerados se a UI mudar.
- Bundle do frontend ~559 kB (aviso do Vite); code-splitting é opcional.

## 6. Arquitetura e convenções de código

Estrutura em camadas (manter até o projeto crescer; depois avaliar feature-first):

```text
br.com.maispapel.api
├── bootstrap/                # seed de demonstração (perfil dev)
├── config/                   # segurança, CORS, OpenAPI, beans
├── controller/               # HTTP fino; sem regra de negócio
├── dto/                      # records de request/response + validação
├── domain/                   # entidades JPA, embeddables e enums
├── exception/                # exceções + @RestControllerAdvice
├── repository/               # Spring Data JPA
└── service/                  # regras de negócio e transações
```

Regras:

- **Controllers** só lidam com HTTP, validação e status codes; nunca expõem entidades.
- **DTOs** são `record`, com sufixo `Request`/`Response` e mapper estático (`fromEntity`).
- **Services** concentram regras e transações (`@Transactional`); leituras usam `readOnly = true`.
- **Entidades** só existem para o JPA. Evite Lombok `@Data` em entidades; getters/setters explícitos são aceitáveis.
- **Dinheiro** sempre `BigDecimal`, escala 2, `RoundingMode.HALF_UP`. Nunca `double`.
- **Datas**: `LocalDate` para datas, `Instant` para timestamps. `America/Sao_Paulo` só na apresentação.
- **IDs**: UUID.
- **Idioma**: código/API em inglês; mensagens de erro e UI em pt-BR.
- **Logs**: SLF4J; nunca logar tokens, chaves ou dados pessoais completos.
- **Injeção**: construtor; nada de `@Autowired` em campo.
- **Comentários**: só o "porquê" não óbvio; não narre o código.

## 7. Domínio e invariantes

- `User` é o dono dos dados. Adicionar `owner_id` em `Product` e `Client` e **filtrar toda query pelo usuário autenticado**. Isso evita IDOR e preserva o comportamento multi-tenant do legado.
- `Client`: nome, telefone, método de envio, endereço embutido, custo de frete, dia/data de entrega Betel, 5 flags de status e compras.
- `Purchase`: referencia `Product` e guarda **snapshot** de `unitPrice`. Adicionar também `productName` snapshot para preservar o histórico se o produto for renomeado/excluído.
- **Pipeline de status** é sequencial: `paymentReceived → productReady → labelGenerated → productPosted → trackingFinalized`. Uma flag só pode ser marcada se a anterior estiver marcada. Implementar em endpoint dedicado (`PATCH /clients/{id}/status`), não no `PUT` completo.
- **"Finalizado" canônico**: as 5 flags verdadeiras. O legado usava 3 flags em algumas telas e 5 em outras; a divergência está documentada na spec.
- **Envio**:
  - `BETEL`: `deliveryDay` ∈ {MONDAY, TUESDAY, WEDNESDAY} e `deliveryDate` obrigatórios.
  - `CORREIOS`: endereço completo (rua, número, bairro, cidade, UF, CEP) e `shippingCost >= 0`; dimensões/peso opcionais, mas validados quando presentes.
  - `TATUI`: sem dados extras.
- **Comissão**: `8% × Σ(unitPrice × quantity)`. **Frete nunca entra na base.** Regra isolada em `CommissionService` e coberta por testes.
- **Relatórios**: filtro por `createdAt` inclusivo, totais gerais e por método, CSV gerado no servidor.
- **Exclusão**: v1 mantém hard delete como o legado; avaliar soft delete depois.

## 8. Persistência (regras duras)

- **Flyway é a fonte da verdade.** `ddl-auto=validate` em todos os ambientes depois da V1. Nunca `update`.
- Migrations são imutáveis: uma alteração = um novo arquivo `V{n}__descricao.sql`.
- Listagens usam `JOIN FETCH`/`@EntityGraph`; nada de N+1. Testar contagem de queries quando houver dúvida.
- Escritas em `@Transactional`; leituras em `@Transactional(readOnly = true)`.
- Compras: `cascade = CascadeType.ALL` + `orphanRemoval = true`; atualização = limpar e re-adicionar na mesma transação.
- Adicionar `@Version` em `Client` (optimistic locking) para evitar perda de atualização em duas abas.
- Índices: `clients(owner_id, created_at)`, `products(owner_id)`, `purchases(client_id)`, `users(email)`.
- Neon free: Hikari com pool pequeno (`maximum-pool-size=5`), connection string pooled e SSL.
- Testes de banco com **Testcontainers/Postgres**, não H2.

## 9. API

- Prefixo recomendado: `/api/v1` (mudar antes da integração do frontend).
- Auth: `POST /api/v1/auth/register`, `/login`, `/refresh` (cookie httpOnly + `X-Requested-With`), `/logout` e `GET /me`.
- Produtos: `GET/POST /api/v1/products`, `GET/PUT/DELETE /api/v1/products/{id}` com paginação.
- Clientes: `GET/POST /api/v1/clients`, `GET/PUT/DELETE /api/v1/clients/{id}`, `PATCH /api/v1/clients/{id}/status`.
- Dashboard: `GET /api/v1/dashboard/summary`.
- Relatórios: `GET /api/v1/reports?from=&to=` e `GET /api/v1/reports.csv?from=&to=`.
- Erros: `ProblemDetail` (RFC 9457) com `type`, `title`, `status`, `detail`, `instance` e erros de campo.
- Status: 201 + `Location`, 204, 400 (validação), 401, 403, 404, 409 (conflito/optimistic lock).
- Paginação: `page`, `size` (máx. 100), `sort` com allowlist.
- OpenAPI: anotações nos controllers, exemplos e respostas de erro; manter o spec gerado atualizado.

## 10. Segurança

- JWT: segredo de ≥ 32 bytes vindo do ambiente; access token curto (15–30 min) + refresh token em cookie `httpOnly` com rotação (Fase 3). O token de 24h atual é temporário.
- BCrypt para senhas; roles `USER`/`ADMIN`; escopo por dono em toda consulta; evitar mass assignment.
- CORS com allowlist (`http://localhost:8080` em dev; domínio de produção).
- CSRF desabilitado só para API stateless com Bearer; se usar cookie de refresh, proteger `/refresh`.
- Rate limit em login e no endpoint de IA.
- Actuator: expor publicamente só `health`/`info`; o resto protegido.
- Segredos só em ambiente; `.env` ignorado; chave Gemini no header, nunca na URL.
- LGPD: telefone e endereço são dados pessoais; minimizar logs, restringir acesso e manter backup seguro.
- Dependências: Dependabot ou OWASP dependency-check no CI.

## 11. Testes e Definition of Done

Pirâmide:

- **Unitário** (`*ServiceTest`, Mockito): regras de negócio, cálculo de comissão, validações.
- **Repositório** (`@DataJpaTest` + Testcontainers): queries, fetch joins, contagem de queries.
- **Web** (`@WebMvcTest` + MockMvc): contrato, validação, status codes, segurança.
- **Integração** (`@SpringBootTest` + Testcontainers): fluxo completo com autenticação.

Convenções: nomes `shouldX_whenY`, Arrange–Act–Assert, sem dependência de rede, dados determinísticos.

**Definition of Done** de qualquer tarefa:

1. `./mvnw verify` verde.
2. Testes novos cobrindo o comportamento (e regressão para todo bug).
3. Migration Flyway quando houver mudança de schema.
4. OpenAPI e mensagens de erro atualizados.
5. Sem segredos, sem `ddl-auto=update`, sem N+1 conhecido.
6. `docs/legacy-feature-spec.md` / matriz de paridade atualizados quando a funcionalidade mudar.

Meta de cobertura: ~80% em services/regras. Cobertura é meio, não fim.

## 12. Fluxo de trabalho com IA

1. **Contexto**: leia `docs/legacy-feature-spec.md`, o código relacionado e o estado atual (§5). Reafirme os critérios de aceite.
2. **Design**: liste endpoints, DTOs, entidades, migration e testes. Para mudanças grandes, use o subagente `spring-architect`.
3. **Implementação em fatia vertical**: domínio → repository → service → DTO → controller → tratamento de erro. Use a skill `spring-feature`.
4. **Schema**: qualquer mudança de banco passa pela skill `db-migration`.
5. **Testes**: use o subagente `test-writer` quando a cobertura não for trivial; rode e mostre a saída.
6. **Revisão**: use `jpa-reviewer` após mexer em entidades/queries e `security-reviewer` em auth/config/release.
7. **Documentação**: atualize spec/paridade e README quando a funcionalidade for visível.
8. **Commit**: pequeno, com mensagem no imperativo; nunca commite `.env`.

Skills e agentes disponíveis:

| Recurso | Quando usar |
|---|---|
| skill `spring-feature` | Implementar endpoint/CRUD/regra de ponta a ponta |
| skill `db-migration` | Criar/alterar schema com Flyway |
| skill `legacy-parity` | Conferir se o novo comportamento bate com o legado |
| skill `portfolio-release` | Preparar demo, deploy e README para recrutadores |
| agente `spring-architect` | Planejar design antes de codar |
| agente `jpa-reviewer` | Revisar JPA, queries, transações e migrations |
| agente `test-writer` | Escrever e executar testes |
| agente `security-reviewer` | Auditar auth, segredos, CORS e dependências |

## 13. Roadmap por fases

### Fase 0 — Fundação segura (1–2 dias) — CONCLUÍDA em 2026-12-14

- Rotacionar chave Gemini e segredo JWT; criar `.env`; `git init`.
- Renomear pacote/artefato para `br.com.maispapel.api` / `mais-papel-api`.
- Adicionar Flyway, criar `V1__baseline.sql` e trocar `ddl-auto` para `validate`.
- `@RestControllerAdvice` + `ProblemDetail`; exceções de domínio.
- CORS, springdoc, Actuator e profiles `dev`/`prod`.
- **Saída**: app sobe com migrations, Swagger acessível, `./mvnw verify` verde, nenhum segredo no repositório.
- **Verificado**: 5 testes verdes; Flyway V1 aplicada no Testcontainers e no Postgres local; health, Swagger, CORS preflight e respostas 400/401/404/409 em `ProblemDetail`.

### Fase 1 — Núcleo de catálogo e clientes (semana 1) — CONCLUÍDA em 2026-12-14

- Escopo por dono (`owner_id`) em products/clients; queries e testes.
- Produtos: paginação, busca, validação, 404 e testes de integração.
- Clientes: CRUD + sincronização de compras + snapshot de nome/preço + validação condicional.
- Seed de dados de demonstração.
- **Saída**: CRUD completo, multi-tenant, sem N+1.
- **Verificado**: 8 testes verdes; Flyway V2–V4 aplicadas; seed dev; IDOR, paginação/busca, validações Betel/Correios, sincronização de compras e snapshot cobertos por `PhaseOneApiIntegrationTest`.

### Fase 2 — Pipeline, dashboard e relatórios (semana 2) — CONCLUÍDA em 2026-12-14

- `PATCH /status` com gating sequencial e optimistic locking.
- Dashboard com agregações SQL (contagens, vendas, comissões, por método).
- Relatórios por período, por método e CSV no servidor.
- Testes de regra + integração.
- **Saída**: paridade funcional com o legado, exceto anexos.
- **Verificado**: 11 testes verdes; V5 aplicada; dashboard, relatório/CSV, gating de status e 409 de versão cobertos por `PhaseTwoApiIntegrationTest`; validação local com o seed demo.

### Fase 3 — Autenticação de produção (semana 3) — CONCLUÍDA em 2026-12-14

- Refresh token `httpOnly` com rotação; access token curto.
- Rate limit no login; headers de segurança; reset de senha (opcional).
- Rodar `security-reviewer`; Dependabot.
- **Saída**: nenhum achado alto de segurança.
- **Verificado**: 16 testes verdes; V6 aplicada; revisão em `docs/security-review.md` sem achados críticos/altos; validação local de cookie, rotação, reuso, logout, headers, CORS com credenciais e 429.

### Fase 4 — Frontend integrado (semana 4) — CONCLUÍDA em 2026-12-15

- Cliente de API tipado (OpenAPI → TypeScript); remover Supabase SDK.
- Fluxo de login JWT/refresh; estados de erro/loading.
- Telas existentes consumindo a API.
- **Saída**: fluxo completo no navegador contra a API local.
- **Verificado**: `npm run build` e `tsc --noEmit` verdes; smoke E2E com Chrome headless (login, dashboard, reload com refresh cookie, clientes, relatórios, produtos) sem erros de console; Supabase removido do frontend (arquivos e dependência).

### Fase 5 — Entrega e portfólio (semana 5) — ENTREGÁVEIS CONCLUÍDOS em 2026-12-16

- Dockerfile multi-stage; compose de produção.
- Neon Free + deploy do backend (Render/VPS) e do frontend (Vercel/Cloudflare Pages).
- Backup `pg_dump` + teste de restore.
- CI no GitHub Actions; README com diagrama, decisões, screenshots/GIF e demo.
- Dados e conta de demonstração.
- **Saída**: URL pública + README vendável.
- **Verificado**: imagens Docker buildadas/executadas (health 200; SPA fallback 200); backup/restore restaurados em banco temporário; `./mvnw verify` 16 verdes; `tsc` + build do frontend verdes; CI, `render.yaml`, `vercel.json`, `docs/deploy.md`, READMEs e 6 screenshots reais.
- **Pendente**: publicar o deploy e preencher as URLs de demo (depende das contas Neon/Render/Vercel do usuário).

### Fase 6 — Diferenciais (opcional, só depois da v1)

- Anexos (Cloudflare R2/Supabase Storage).
- Parse de pedidos por IA com segurança (header, rate limit, validação).
- Audit log e observabilidade (Micrometer/Actuator).

## 14. Anti-goals (não fazer)

- **Kafka, MongoDB e microsserviços**: não são justificados por um CRUD pequeno. Adicionam operação, falhas e custo sem melhorar o sinal para a vaga; entrevistadores percebem design movido a buzzword. Se quiser estudar, faça um laboratório separado.
- **Angular agora**: dobraria o trabalho de frontend e atrasaria o portfólio; o React existente já está bom. Só considere depois da v1 e se as vagas-alvo pedirem.
- **DDD tático completo, CQRS, event sourcing**: excesso para este domínio.
- **Lombok `@Data` em entidades**: esconde comportamento; prefira explícito.
- **H2 nos testes**: diverge do Postgres; use Testcontainers.
- **Reescrever componentes shadcn/ui**: componha, não reescreva.
- **Features fora da spec antes da paridade**: primeiro o que a cliente usa, depois extras.

## 15. Decisões abertas

- Migrar os dados reais da cliente ou começar com seed de demonstração? (Usuários do Supabase precisam ser recriados; exportar produtos/clientes/compras via `pg_dump`.)
- Nome definitivo do pacote/artefato.
- Anexos: Cloudflare R2, Supabase Storage ou disco local no VPS.
- Angular: sim/não e quando.
- Manter o parse por IA no produto? Se sim, definir custo, limites e segurança.
- Soft delete de clientes/produtos.

## 16. Referências

- Especificação funcional: `docs/legacy-feature-spec.md`
- Decisão de stack e banco: `docs/stack-decision.md`
- Revisão de segurança: `docs/security-review.md`
- Frontend integrado: `../system-mais-papel-front` (`src/api/`, `AGENTS.md`, `openapi/mais-papel.openapi.json`)
- Frontend/legado: `../system-mais-papel-front/AGENTS.md`
- DIO (repositório separado): `../dio-agent/README.md` e `../dio-agent/skills/`
