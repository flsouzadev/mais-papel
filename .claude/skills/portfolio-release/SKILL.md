---
name: portfolio-release
description: Prepara o Mais Papel para demonstração em portfólio e entrega à cliente — checklist de testes, segurança, deploy, backups, README e narrativa de entrevista. Usar antes de publicar uma release ou demo.
---

# Skill: release de portfólio

## Quando usar

- Antes de publicar a demo para recrutadores.
- Antes de entregar o sistema à cliente.
- Ao revisar o que falta para a v1.

## Checklist

### Código e testes

- [ ] `./mvnw verify` verde; CI passando no GitHub Actions.
- [ ] Testes de comissão, status, CRUD de cliente e isolamento por dono.
- [ ] Nenhum `TODO` crítico, `System.out.println` ou stack trace exposta.
- [ ] Código morto removido; pacote renomeado (`br.com.maispapel.api`).

### Segurança

- [ ] Nenhum segredo no repositório/histórico; `.env` ignorado.
- [ ] JWT com segredo forte e expiração curta; refresh implementado ou risco documentado.
- [ ] Escopo por dono em todas as consultas; teste de IDOR.
- [ ] CORS restrito; Actuator protegido; rate limit no login.
- [ ] Dependabot/OWASP sem vulnerabilidades altas.

### Infra e dados

- [ ] Flyway aplica do zero em banco vazio (teste com Testcontainers).
- [ ] Neon (ou VPS) configurado; connection string pooled; SSL.
- [ ] `pg_dump` diário + restore testado.
- [ ] Seed/demo data sem dados pessoais reais.
- [ ] Variáveis de ambiente documentadas (`backend/.env.example`).

### Deploy

- [ ] Dockerfile multi-stage; imagem final enxuta (JRE 21).
- [ ] Backend no Render/Railway/VPS com HTTPS.
- [ ] Frontend na Vercel/Cloudflare Pages apontando para a API.
- [ ] Health check e logs funcionando.
- [ ] Cold start documentado (se free tier).

### README (o recrutador lê primeiro)

- [ ] Problema real e contexto (papelaria).
- [ ] Diagrama de arquitetura (React → API → Postgres).
- [ ] Stack e por que cada escolha.
- [ ] Como rodar localmente (comandos copiáveis).
- [ ] Como rodar testes.
- [ ] Decisões/trade-offs (N+1, orphanRemoval, comissão 8%, por que não Kafka/microsserviços).
- [ ] Screenshots/GIF das telas.
- [ ] Link da demo + credenciais de demonstração.
- [ ] Limitações e próximos passos.

### Narrativa de entrevista

- [ ] Sei explicar o legado e por que reescrevi.
- [ ] Sei defender a regra de comissão e o bug corrigido.
- [ ] Sei explicar fetch join vs. N+1.
- [ ] Sei explicar cascade/orphanRemoval e sincronização de compras.
- [ ] Sei explicar JWT, BCrypt, CORS e escopo por dono.
- [ ] Sei explicar Flyway e por que não `ddl-auto=update`.
- [ ] Sei explicar por que **não** usei Kafka/Mongo/microsserviços.

## Saída

Relatório com status por seção, os 3 gaps de maior impacto e o próximo passo. Não publique uma demo com dados reais da cliente.
