# Revisão de segurança — backend Mais Papel

> Data: **2026-12-14**. Escopo: API Spring Boot (autenticação, autorização, configuração, endpoints, dependências).
> Metodologia: checklist de `.claude/agents/security-reviewer.md`, revisão manual do código e validação em execução local.

## Resumo

Nenhum achado **crítico** ou **alto** em aberto. Os riscos encontrados nas fases anteriores foram corrigidos:
segredos em `application.properties`, token de 24h sem renovação, ausência de rate limit, ausência de headers
de segurança e Swagger público em produção. Os riscos residuais estão listados ao final.

## Verificações

### Segredos
- [x] Nenhuma chave/senha real nos fontes versionados; `backend/.env` está no `.gitignore` (permissão `600`).
- [x] A chave Gemini antiga foi revogada pelo responsável; a nova fica apenas no `.env`.
- [x] `application-prod.properties` **exige** `JWT_SECRET`, `DB_URL`/`DB_USER`/`DB_PASSWORD` e `APP_CORS_ALLOWED_ORIGINS` do ambiente.
- [x] Chave Gemini enviada no header `x-goog-api-key` (nunca em query string); falhas não logam prompt nem chave.
- [x] `.env.example` contém apenas placeholders.

### Autenticação e sessão
- [x] Senhas com BCrypt.
- [x] Access token JWT curto: **15 minutos** (`jwt.expiration-ms=900000`).
- [x] Refresh token **opaco** (32 bytes aleatórios), armazenado apenas como **hash SHA-256**, com expiração de 7 dias.
- [x] Cookie `refresh_token` com `HttpOnly`, `Path=/api/v1/auth`, `SameSite` configurável e `Secure` em produção.
- [x] Rotação a cada refresh; reuso de token já rotacionado revoga todas as sessões ativas do usuário.
- [x] Logout revoga o refresh token e limpa o cookie.
- [x] Refresh/logout exigem o header `X-Requested-With: XMLHttpRequest` (mitigação de CSRF com cookie).
- [x] `/api/v1/auth/me` exige Bearer; rotas de auth permitidas explicitamente (sem `/auth/**` aberto).
- [x] Respostas de erro 401/403 padronizadas em `ProblemDetail`, sem stack trace.

### Autorização
- [x] `Product` e `Client` filtrados por `owner_id` em todas as consultas/mutações (IDOR coberto em teste de integração).
- [x] Compras só aceitam produtos do próprio dono.
- [x] Registro sempre cria `Role.USER`; sem mass assignment de papel/dono.
- [x] Role ADMIN reservada para evolução futura, sem endpoints administrativos expostos.

### Cabeçalhos, CORS e transporte
- [x] CORS com origens explícitas e `allowCredentials=true`; `X-Requested-With` permitido no preflight.
- [x] `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer`, `Permissions-Policy` restritiva.
- [x] HSTS aplicado pelo Spring Security em requisições HTTPS.
- [x] `server.forward-headers-strategy=framework` para IP/HTTPS corretos atrás de proxy (Render/Railway).
- [x] Swagger/OpenAPI desabilitados em produção (`application-prod.properties`); disponíveis em `dev`.
- [x] Actuator expõe apenas `health` e `info`; `show-details=never` em produção.

### Rate limit
- [x] Por IP e endpoint, com janela de 60s: login 10, registro 5, refresh 30, IA 10.
- [x] Excesso retorna **429** `ProblemDetail`, `Retry-After` e headers de segurança.
- [x] Testes unitários do `RateLimitService` e validação local (429 na 11ª tentativa de login / 6ª de registro).

### Entrada, erros e dados
- [x] Bean Validation nos DTOs; `ProblemDetail` para 400/404/405/406/409/415/422/502/500.
- [x] Handler genérico loga no servidor e devolve mensagem genérica ao cliente (sem vazamento de SQL/stack).
- [x] JPA com queries parametrizadas; sem SQL concatenado.
- [x] Telefone/endereço tratados como dados pessoais: logs mínimos, acesso restrito por dono (LGPD).
- [x] Uploads/anexos não implementados ainda (fora da v1).

### Dependências
- [x] `.github/dependabot.yml` configurado para Maven e GitHub Actions (atualização semanal).
- [ ] Scanner de CVE (OWASP dependency-check) não executado nesta rodada; Dependabot cobre o básico.

## Riscos residuais e recomendações

| Risco | Severidade | Mitigação atual / recomendação |
|---|---|---|
| Rate limit em memória (instância única) | Baixo | Suficiente para o deploy atual; migrar para Redis/Bucket4j se escalar horizontalmente |
| CSRF em refresh/logout com `SameSite=None` em prod | Baixo | Header `X-Requested-With` + CORS allowlist + HTTPS; se frontend e API forem do mesmo site, usar `COOKIE_SAME_SITE=Lax` |
| `X-Forwarded-For` confiado via `forward-headers-strategy` | Baixo | Manter a API atrás de proxy confiável; não expor diretamente sem proxy |
| Access token em memória no frontend | — | O frontend deve guardar o access token em memória (não `localStorage`); o refresh fica no cookie `httpOnly` |
| Reset de senha não implementado | Baixo | Requer SMTP; previsto como opcional na Fase 6. Mitigação temporária: admin redefine manualmente |
| Rate limit de login só por IP | Baixo | Considerar bloqueio por conta/email em evolução futura |
| Sem MFA / audit log | Informativo | Fora do escopo desta v1; bom tema de evolução |

## Evidências

- `./mvnw verify` → **16 testes verdes**, incluindo `PhaseThreeApiIntegrationTest` (cookie, rotação, reuso, logout, headers) e `RateLimitServiceTest`.
- Validação local: `HttpOnly`, `SameSite=Lax`, `Path=/api/v1/auth`, `Max-Age=604800`, `expiresIn=900`, reuso → 401 + revogação, logout → 204, headers presentes no 401, CORS com credenciais, 429 + `Retry-After: 60`.
- Flyway V1–V6 aplicadas (V6 = `refresh_tokens`).
