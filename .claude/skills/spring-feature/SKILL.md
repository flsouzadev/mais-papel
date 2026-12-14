---
name: spring-feature
description: Implementa uma funcionalidade do backend Mais Papel de ponta a ponta — domínio, migration, repositório, serviço, DTO, controller e testes — seguindo as convenções do projeto. Usar quando o pedido for adicionar ou alterar endpoint, CRUD ou regra de negócio no Spring Boot.
---

# Skill: funcionalidade Spring de ponta a ponta

## Quando usar

- "Adicione o endpoint X", "crie o CRUD de Y", "implemente a regra Z".
- Mudança de comportamento da API que envolve service + controller + testes.

**Não usar** para mudanças só de UI, ajustes simples de configuração ou quando o design ainda não foi acordado — nesse caso, use antes o agente `spring-architect`.

## Antes de codar

1. Leia `AGENT.md` (§6–§11) e a história relevante em `docs/legacy-feature-spec.md`.
2. Localize o código existente com Grep/Glob e siga o padrão das classes vizinhas.
3. Reafirme em 3–6 linhas: critérios de aceite, endpoints, status codes, regra de negócio e o que está fora de escopo.
4. Se houver mudança de schema, execute primeiro a skill `db-migration`.
5. Se houver mais de uma alternativa razoável de design, apresente as opções e peça a decisão.

## Processo

1. **Domínio**: ajuste entidade/embeddable/enum. Mantenha invariantes simples no domínio; regras que dependem de outros agregados vão para o service.
2. **Repositório**: adicione query methods. Use `JOIN FETCH`/`@EntityGraph` em listagens com relacionamentos. Pagine quando a lista puder crescer.
3. **Service**: implemente a regra em `@Transactional`. Leitura com `@Transactional(readOnly = true)`. Lance exceções de domínio (`NotFoundException`, `BusinessException`, `ConflictException`).
4. **DTOs**: `record` de request/response; Bean Validation no request; mapper estático `fromEntity` no response. Nunca retorne entidade.
5. **Controller**: fino. `@Valid`, status correto (`201` + `Location` na criação, `204` no delete, `200` no restante). Sem regra de negócio.
6. **Erros**: garanta que o `@RestControllerAdvice` converte as exceções em `ProblemDetail` com mensagens em pt-BR.
7. **OpenAPI**: anote com `@Operation`/`@ApiResponse` quando o springdoc estiver configurado; documente os erros.
8. **Testes**: siga a matriz abaixo.
9. **Verificação**: rode `./mvnw -q -Dtest=<Testes> test` e depois `./mvnw verify`. Mostre a saída real; se falhar, corrija antes de declarar concluído.
10. **Documentação**: atualize a spec/matriz de paridade se o comportamento for novo ou divergente; atualize o README se for visível ao usuário.

## Matriz de testes

| Camada | Ferramenta | O que cobrir |
|---|---|---|
| Regra/serviço | JUnit 5 + Mockito | Caminho feliz, limites, exceções, cálculos `BigDecimal` |
| Repositório | `@DataJpaTest` + Testcontainers | Query, fetch join, paginação, constraint |
| Controller | `@WebMvcTest` + MockMvc | Contrato JSON, 400 de validação, 404, 401/403, headers |
| Integração | `@SpringBootTest` + Testcontainers | Fluxo completo com segurança e banco real |

Convenções de teste: nomes `should..._when...`; Arrange–Act–Assert; sem rede; dados determinísticos; um comportamento por teste; regressão para todo bug.

## Convenções que não podem falhar

- Dinheiro `BigDecimal`, escala 2, `HALF_UP`; nunca `double`.
- Toda consulta de dados do usuário filtra pelo dono (`owner_id`).
- Schema só via Flyway; nunca `ddl-auto=update`.
- Nenhum segredo em código ou log.
- Nenhuma entidade em JSON; nenhum `@Transactional` em controller.
- Nenhum N+1 em listagens.
- Mensagens de erro em pt-BR; código em inglês.

## Definition of Done

- [ ] `./mvnw verify` verde.
- [ ] Testes novos cobrindo regra e contrato.
- [ ] Migration criada (se houve mudança de schema).
- [ ] OpenAPI e respostas de erro documentados.
- [ ] Sem N+1, sem segredo, sem `ddl-auto=update`.
- [ ] Spec/matriz de paridade atualizada.

## Formato da resposta final

1. O que foi implementado (2–4 linhas).
2. Arquivos alterados.
3. Como foi testado (comando + resultado real).
4. Decisões/trade-offs e pendências.
