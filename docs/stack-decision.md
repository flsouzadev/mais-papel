# Decisão de stack — Mais Papel

> Revisado em **2026-12-09**. Números de free tier verificados nas páginas oficiais nesta data; confirme antes de contratar, pois planos mudam.

## 1. Contexto e restrições

- Sistema real para uma papelaria, com **um usuário principal** e volume baixo (centenas a poucos milhares de registros por ano).
- Precisa ser **barato ou gratuito**: a cliente não paga infraestrutura e o desenvolvedor não quer custo por hora de banco.
- É **portfólio** para vaga Java/Spring: o código e as decisões serão avaliados em entrevista.
- Desenvolvimento assistido por IA, com o desenvolvedor vindo de Go.
- O legado já tem um frontend React pronto e funcional; não há motivo para jogá-lo fora.

## 2. Decisão em uma tabela

| Área | Decisão | Por quê |
|---|---|---|
| Backend | **Java 21 + Spring Boot 4.1.x** (Maven) | É a stack da vaga-alvo; Spring Security/JPA/Flyway/Testcontainers são exatamente o que entrevistas cobram |
| Banco | **PostgreSQL + Flyway** | Relacional, gratuito, padrão de mercado; migrations demonstram maturidade |
| Banco gerenciado (v1) | **Neon Free** | 1 GB, sem pausa por inatividade, auto-resume, sem cartão |
| Banco gerenciado (alternativa) | Supabase Free | Familiar ao legado, mas pausa após 1 semana e 500 MB |
| Deploy demo | Render Free ou Railway Free | Custo zero; aceita cold start |
| Deploy cliente | VPS barato (Docker Compose) ou Oracle Always Free | Custo fixo baixo, sem cold start, controle do Postgres |
| Frontend v1 | **React 18 + Vite + TS + shadcn/ui + Tailwind + TanStack Query** | Já existe, é bonito e reduz o tempo até o deploy |
| Frontend opcional | Angular, depois da v1 | Só se as vagas-alvo pedirem; não atrasar o portfólio |
| Documentação | springdoc-openapi + Swagger UI | API navegável é diferencial em portfólio |
| Testes | JUnit 5 + Mockito + AssertJ + Testcontainers + MockMvc | Profundidade de backend que entrevistadores valorizam |
| CI/CD | GitHub Actions | Build/test automatizado e badge no README |

## 3. Por que Java/Spring e não Go

- A vaga-alvo é Java + Spring. Um portfólio em Go diluiria o sinal principal.
- O ecossistema Spring resolve bem o domínio: JPA para o modelo relacional, Security para JWT, Validation para entrada, Flyway para schema, Testcontainers para integração.
- Go continua sendo uma vantagem na entrevista: use-o para **comparar** (ex.: injeção de dependência explícita vs. container do Spring; `database/sql` vs. JPA; `net/http` vs. MVC). Não construa o mesmo app em Go agora.
- Java 21 é a LTS mais comum em vagas; o projeto já está configurado para ela. Java 25 pode ser citado, mas 21 é o padrão seguro.

### Versão do Spring Boot

O projeto usa **Spring Boot 4.1.1**. A maioria dos tutoriais ainda é 3.x; os conceitos (beans, filtros, JPA, `@Transactional`) são os mesmos. Não faça downgrade só para seguir tutorial. Em Boot 4, os starters foram modularizados (`spring-boot-starter-webmvc`, starters de teste específicos) — siga o `pom.xml` existente.

## 4. Banco de dados: comparação de free tiers (2026-12-09)

| Provedor | Limites gratuitos | Inatividade | Cartão | Observações |
|---|---|---|---|---|
| **Neon Free** | 1 GB por projeto; 100 CU-horas/mês; 100 projetos; 10 branches | Compute suspende após 5 min e **retoma sozinho** na próxima query; não pausa o projeto por inatividade | Não | **Recomendado para v1**; branching ajuda no desenvolvimento |
| **Supabase Free** | 500 MB de banco; 1 GB de arquivos; 2 projetos ativos | Projeto **pausa após 1 semana** sem uso | Não informado | Familiar ao legado; útil se quiser manter Storage; Auth não será usado |
| **Railway Free** | US$ 5 de crédito recorrente/mês; 1 projeto; 3 serviços; 500 MB | Serviços dormem após 5–10 min sem tráfego | Não | Banco limitado no free; bom para demo, não para cliente |
| **Render Free** | Postgres free (256 MB RAM, 100 conexões); web service 512 MB | A página não confirma expiração nem spin-down; serviços free costumam hibernar | Não informado | Demo apenas; planos pagos: banco a partir de US$ 6/mês, web a partir de US$ 7/mês |
| **VPS próprio** | Postgres 16 em Docker | Não dorme | — | Custo fixo (faixa de €4–6/mês; confirme); controle total, mais operação |
| **Oracle Always Free** | VM ARM gratuita (sujeito a disponibilidade/região) | Não dorme | Sim (cadastro) | Alternativa para hospedar API + Postgres no mesmo host |

### Recomendação

1. **Portfólio/v1:** Neon Free para o Postgres + Render Free (ou Railway Free) para a API + Vercel/Cloudflare Pages para o frontend. Custo total: **R$ 0**. Cold start de 30–60 s é aceitável para demo; deixe isso claro no README.
2. **Cliente real:** se ela usar o sistema esporadicamente, o Neon Free já resolve e não pausa por inatividade. Se precisar de disponibilidade imediata e sem cold start, mova API + Postgres para um **VPS de preço fixo** (Docker Compose) ou Oracle Always Free. Ainda assim, o custo é fixo e baixo — não é banco por hora.
3. **Supabase:** mantenha apenas como fonte dos dados legados (exportação) ou como Storage de anexos. Não use o Auth dele no novo sistema; o Spring Security assume esse papel.

### Cuidados de conexão e operação

- O frontend **nunca** acessa o banco; só a API. Isso elimina a necessidade de expor chaves/RLS ao navegador.
- No Neon Free, use a **connection string pooled** e limite o Hikari a ~5 conexões.
- Ative SSL (`sslmode=require`).
- **Backup:** `pg_dump` diário para Cloudflare R2/local + teste de restore. Free tier não é backup.
- Se a cliente tiver dados reais, migre por `pg_dump`/CSV e valide somas antes de trocar (ver `docs/legacy-feature-spec.md` §11).
- Dados pessoais (telefone/endereço): acesso restrito, logs mínimos, backup protegido — LGPD.

## 5. Frontend

### Decisão: manter React

- O app legado já tem todas as telas, componentes shadcn/ui e uma identidade visual pronta. Reescrever em Angular/Next.js atrasaria o portfólio em semanas sem melhorar o sinal para a vaga Java.
- O diferencial da vaga está no **backend**: API bem modelada, testes, segurança, migrations e deploy. O React existente mostra que você entrega full-stack.
- Trabalho necessário: trocar o SDK do Supabase por um cliente HTTP tipado, adicionar tratamento de JWT, erros e loading.

### Como integrar

- `VITE_API_URL` para a base da API.
- TanStack Query continua; as chaves passam a ser `["products"]`, `["clients"]`, `["dashboard", from, to]`.
- Gerar tipos TypeScript a partir do OpenAPI (`openapi-typescript`) — elimina divergência entre back e front e é um ótimo assunto de entrevista.
- Tokens: access token em memória + refresh em cookie `httpOnly` (Fase 3); nunca em `localStorage` se puder evitar.
- Remover `@supabase/supabase-js` e as chaves do bundle.

### Quando considerar Angular

- Se as vagas que você está mirando listarem Angular como requisito forte (comum em consultorias Java no Brasil).
- Depois da v1 deployada. Construa **um módulo** (login + relatórios) em Angular para mostrar a stack, sem jogar fora o React.
- Não faça React e Angular em paralelo: o custo dobra e nada fica pronto.

### Por que não Next.js ou Thymeleaf

- Next.js adiciona SSR/hidratação sem necessidade: é um SPA interno.
- Thymeleaf jogaria fora o frontend existente e reduziria o sinal de full-stack moderno. O objetivo é API REST + SPA.

## 6. Testes e CI

- Unitários para regras (comissão, validação, transições).
- Repositório com Testcontainers/Postgres (não H2).
- Web com MockMvc (contrato, validação, segurança).
- Integração com `@SpringBootTest` + Testcontainers.
- CI: `./mvnw verify` em push/PR; Dependabot; opcionalmente análise de código.
- Meta: 80% em services; testes de regressão para cada bug corrigido.

## 7. Consequências e trade-offs

- **Spring Boot 4** é atual, mas há menos conteúdo que 3.x; a documentação oficial e o ecossistema continuam válidos.
- **Free tiers** têm cold start/pausa; para demo é aceitável, para cliente com SLA é melhor VPS fixo.
- **Neon Free** é folgado para este domínio (1 GB), mas não é backup nem alta disponibilidade.
- **Manter React** acelera a entrega, mas não adiciona Angular ao currículo; resolva isso depois, com um módulo pequeno, se necessário.
- **Sem Kafka/Mongo/microsserviços**: a arquitetura fica simples e defensável. Em entrevista, explique por que *não* usou — isso demonstra maturidade.

## 8. Fontes

- Neon — planos e limites: <https://neon.com/pricing>
- Supabase — planos e limites: <https://supabase.com/pricing>
- Render — preços: <https://render.com/pricing>
- Railway — preços: <https://railway.com/pricing>
