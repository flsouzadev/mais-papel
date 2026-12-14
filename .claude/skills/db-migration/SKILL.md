---
name: db-migration
description: Cria ou altera o schema do Postgres do Mais Papel com migrations Flyway versionadas, atualiza as entidades JPA e valida com Testcontainers. Usar sempre que uma feature exigir tabela, coluna, índice, constraint ou backfill.
---

# Skill: migration de banco com Flyway

## Quando usar

- Nova entidade/tabela, coluna, índice, constraint, enum persistido ou backfill de dados.

**Nunca** edite uma migration já aplicada e **nunca** use `ddl-auto=update` como solução.

## Antes de começar

1. Leia `AGENT.md` §8 e `docs/legacy-feature-spec.md` §4.
2. Verifique `backend/src/main/resources/db/migration/` (na Fase 0 ainda não existe).
3. Confirme se há dados existentes que precisem de backfill.

## Processo

1. **Versão**: crie `V{n}__descricao_em_snake_case.sql`; nunca reaproveite número.
2. **SQL (Postgres)**:
   - `uuid` como PK; padronize entre UUID gerado pela aplicação e `gen_random_uuid()`.
   - `numeric(12,2)` para dinheiro; `timestamptz` para timestamps; `date` para datas.
   - `boolean not null default false` para flags.
   - FKs com `ON DELETE` definido conscientemente; índice em toda FK e em colunas de filtro.
   - `CHECK` para enums/valores válidos quando não houver tabela de domínio.
3. **Entidade**: ajuste o mapeamento para refletir o SQL exatamente.
4. **Validação**: mude `spring.jpa.hibernate.ddl-auto=validate` e rode aplicação/testes.
5. **Baseline (Fase 0)**: com o schema atual gerado pelo Hibernate, crie `V1__baseline.sql` equivalente; recrie o volume local (`docker compose down -v && docker compose up -d`) para nascer limpo. Para banco já existente, use `flyway baseline` uma única vez e documente.
6. **Backfill**: para coluna `not null`, adicione com default/backfill e só depois restrinja; em volumes maiores, faça em migrations separadas.
7. **Teste**: `@DataJpaTest` + Testcontainers que cria o schema via Flyway e exercita a query/constraint.
8. **Verificação**: `./mvnw verify`; confira `flyway_schema_history`.

## Regras

- Migrations são **forward-only**; rollback = nova migration compensatória.
- Tudo em `snake_case`; evite nomes reservados.
- Não remova coluna em uso sem migrar dados e ajustar o código antes.
- Índices mínimos: `clients(owner_id, created_at)`, `products(owner_id)`, `purchases(client_id)`, `users(email)`.
- Testes nunca usam H2; sempre Postgres via Testcontainers.
- Registre decisões de modelagem no cabeçalho da migration ou na descrição do PR.

## Definition of Done

- [ ] Migration nova, imutável, versionada.
- [ ] Entidade alinhada; `ddl-auto=validate`.
- [ ] Teste de repositório com Testcontainers passando.
- [ ] Backfill considerado (se aplicável).
- [ ] `./mvnw verify` verde.
