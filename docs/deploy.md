# Deploy — Mais Papel

Caminho recomendado (custo zero): **Neon Free** (Postgres) + **Render Free** (API) + **Vercel/Cloudflare Pages** (frontend).
Alternativa para cliente/VPS: `docker-compose.prod.yml` com API + Postgres e proxy HTTPS na frente.

## 0. Visão geral

```text
Neon (Postgres)  ←→  Render (Spring Boot / Docker)  ←→  Vercel (React / Vite)
        ↑                      ↑
   Flyway na subida     /api/v1 (Bearer + cookie httpOnly)
```

Repositórios:

- Backend: <https://github.com/flsouzadev/mais-papel>
- Frontend: <https://github.com/flsouzadev/system-mais-papel-front>

## 1. Banco — Neon Free

1. Crie um projeto no Neon (plano Free: 1 GB, 100 CU-horas/mês, auto-suspend após 5 min e auto-resume).
2. Em **Connect**, copie os dados da connection string (use a **pooled** para a aplicação e a **direct** para backup/restore):
   - host (`ep-...neon.tech`)
   - database (`neondb` ou o nome escolhido)
   - user e password
3. Monte as variáveis para o backend:
   ```text
   DB_URL=jdbc:postgresql://<host>/<database>?sslmode=require
   DB_USER=<user>
   DB_PASSWORD=<password>
   ```
4. As migrations Flyway (V1–V6) rodam automaticamente na subida da API; não há passo manual de schema.

## 2. Backend — Render

### Opção A: Blueprint (recomendado)

1. No Render: **New → Blueprint** e selecione o repositório `mais-papel`. O [`render.yaml`](../render.yaml) já descreve o serviço Docker.
2. Preencha as variáveis marcadas com `sync: false`:
   - `DB_URL`, `DB_USER`, `DB_PASSWORD` (Neon)
   - `JWT_SECRET` (ex.: `openssl rand -base64 48`)
   - `APP_CORS_ALLOWED_ORIGINS` (URL do frontend, ex.: `https://system-mais-papel-front.vercel.app`)
   - `GEMINI_API_KEY` (opcional)
3. `SPRING_PROFILES_ACTIVE`:
   - `prod` — produção normal;
   - `prod,demo` — cria uma única vez o usuário/produtos/cliente de demonstração (`demo@maispapel.local` / `demo12345`).
4. `COOKIE_SECURE=true` e `COOKIE_SAME_SITE=None` já vêm no blueprint (frontend e API em sites diferentes).
5. Deploy. Health check: `/actuator/health`. Anote a URL pública (`https://<serviço>.onrender.com`).

### Opção B: Web Service manual

- Runtime: **Docker**; Dockerfile: `backend/Dockerfile`; contexto: `backend`.
- Health check path: `/actuator/health`.
- Plano Free (o serviço hiberna por inatividade e tem cold start).
- Variáveis: as mesmas acima.

> Em produção o Swagger fica desabilitado (`application-prod.properties`). O contrato OpenAPI está versionado em
> `../system-mais-papel-front/openapi/mais-papel.openapi.json`.

## 3. Frontend — Vercel ou Cloudflare Pages

### Vercel

1. **Add New Project** → repositório `system-mais-papel-front`.
2. Framework: Vite; build `npm run build`; output `dist` (detectado automaticamente).
3. Variável de ambiente: `VITE_API_URL=https://<api>.onrender.com/api/v1`.
4. O `vercel.json` já faz o rewrite de SPA para `index.html`.
5. Deploy. Anote a URL (ex.: `https://system-mais-papel-front.vercel.app`).

### Cloudflare Pages

- Build command: `npm run build`; output: `dist`.
- Variável `VITE_API_URL` igual à acima.
- O `public/_redirects` já configura o fallback de SPA.

### Ajuste final de CORS

Depois de ter a URL do frontend, atualize no Render:

```text
APP_CORS_ALLOWED_ORIGINS=https://system-mais-papel-front.vercel.app
```

Use a origem **sem barra final**; se houver mais de uma (ex.: domínio custom), separe por vírgula.
Se frontend e API forem do mesmo site (ex.: `app.seudominio.com` e `api.seudominio.com`), você pode usar
`COOKIE_SAME_SITE=Lax`; em sites diferentes (Vercel × Render) mantenha `None` + `COOKIE_SECURE=true`.

## 4. Checklist pós-deploy

- [ ] `curl https://<api>.onrender.com/actuator/health` → `{"status":"UP"}`.
- [ ] Abrir o frontend, fazer login com a conta demo (ou cadastrar uma) e criar um produto/cliente.
- [ ] Confirmar que o refresh funciona: recarregar a página em `/clientes` mantém a sessão.
- [ ] Exportar CSV em `/relatorios`.
- [ ] Configurar backup: `DATABASE_URL=<direct-url> ./scripts/backup.sh` e agendar (cron/GitHub Actions) com destino fora do repo.
- [ ] Testar restore em um banco temporário com `scripts/restore.sh`.
- [ ] Preencher as URLs de demo no `README.md` dos dois repositórios.

## 5. Alternativa — VPS com Docker Compose

Requisitos: Docker + Docker Compose e um domínio apontando para o VPS (para HTTPS).

No repositório do backend:

```bash
cp .env.prod.example .env.prod
# edite .env.prod: DB_PASSWORD, JWT_SECRET, APP_CORS_ALLOWED_ORIGINS, COOKIE_*
# opcional: SPRING_PROFILES_ACTIVE=prod,demo para criar a conta demo
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

- A API fica em `127.0.0.1:8081` e o Postgres em `127.0.0.1:5432` (ambos só no host).
- Coloque um proxy HTTPS na frente (ex.: Caddy):

```caddyfile
api.seudominio.com {
    reverse_proxy 127.0.0.1:8081
}
```

- Frontend (imagem multi-stage com nginx):

```bash
cd ../system-mais-papel-front
docker build --build-arg VITE_API_URL=https://api.seudominio.com/api/v1 -t mais-papel-front .
docker run -d --name mais-papel-front -p 127.0.0.1:8080:80 --restart unless-stopped mais-papel-front
```

- Backup no VPS: `DATABASE_URL=postgresql://$DB_USER:$DB_PASSWORD@localhost:5432/maispapel_db ./scripts/backup.sh`.
- Em produção, `COOKIE_SAME_SITE=Lax` se frontend e API estiverem no mesmo domínio; use `None` + HTTPS caso contrário.

## 6. Variáveis de ambiente

| Variável | Onde | Descrição |
|---|---|---|
| `DB_URL` | backend | `jdbc:postgresql://host:porta/banco?sslmode=require` |
| `DB_USER` / `DB_PASSWORD` | backend | credenciais do Postgres |
| `JWT_SECRET` | backend | segredo HMAC ≥ 32 bytes (obrigatório em `prod`) |
| `APP_CORS_ALLOWED_ORIGINS` | backend | origens do frontend, separadas por vírgula |
| `COOKIE_SECURE` | backend | `true` em HTTPS/prod; `false` em dev |
| `COOKIE_SAME_SITE` | backend | `None` (sites diferentes) ou `Lax` (mesmo site) |
| `SPRING_PROFILES_ACTIVE` | backend | `prod` ou `prod,demo` |
| `GEMINI_API_KEY` | backend | opcional (parse de pedidos por IA) |
| `VITE_API_URL` | frontend (build) | ex.: `https://api.exemplo.com/api/v1` |

## 7. Troubleshooting

- **Login 401 / cookie não persiste em produção:** verifique HTTPS, `COOKIE_SECURE=true`, `COOKIE_SAME_SITE` e se `APP_CORS_ALLOWED_ORIGINS` contém exatamente a origem do frontend (sem barra final).
- **CORS bloqueado:** a origem do frontend precisa estar em `APP_CORS_ALLOWED_ORIGINS`; o backend permite credenciais.
- **Primeira requisição lenta no Render Free:** cold start do serviço hibernado; aguarde o health ficar `UP`.
- **Falha do Flyway no Neon:** confirme `sslmode=require` e as credenciais; o banco precisa estar acessível pela connection string.
- **Render não encontra o jar:** o build usa `backend/Dockerfile` com contexto `backend`; confira o blueprint.
