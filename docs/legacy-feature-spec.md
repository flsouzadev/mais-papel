# Especificação funcional — Mais Papel (legado)

> Levantada em **2026-12-09** a partir de `../controle-papelaria/venda-facil-control` (React 18 + TypeScript + Vite + shadcn/ui + Tailwind + Supabase).
> Esta é a **fonte da verdade** para a paridade do novo backend. Onde o código legado divergir desta spec, a spec vence; registre a divergência e pergunte antes de mudar uma regra.

## 1. Visão geral

Aplicação de controle de vendas e envios de uma papelaria. Fluxo principal:

```text
produto → cliente/pedido → produção → etiqueta → postagem → rastreio finalizado
                                                               ↓
                                                     relatórios e comissão
```

O sistema não é um PDV nem controla estoque. Ele acompanha o ciclo de fulfillment de pedidos já vendidos.

## 2. Atores e autenticação

- Usuária da papelaria, autenticada por e-mail e senha (Supabase Auth).
- Não há papéis, compartilhamento entre usuários ou recuperação de senha.
- Todos os dados são isolados por `user_id`.
- Rotas privadas redirecionam para `/auth` quando não há sessão.

## 3. Rotas e telas

| Rota | Tela | Função |
|---|---|---|
| `/auth` | Login/cadastro | E-mail e senha |
| `/` | Dashboard | Cards de totais e progresso por método de envio |
| `/produtos` | Produtos | Lista, edição e exclusão |
| `/produtos/novo` | Novo produto | Nome e preço |
| `/clientes` | Clientes ativos | Clientes que ainda não concluíram as 5 etapas |
| `/clientes/novo` | Novo cliente | Nome, telefone, envio, compras e status |
| `/clientes/:clientId` | Detalhes do cliente | Pipeline de status, compras, frete e totais |
| `/envio/:method` | Envio por método | `betel`, `correios` ou `tatui`; pendentes do método |
| `/finalizados` | Finalizados | Clientes concluídos + comissão total |
| `/relatorios` | Relatórios | Filtro por período, resumo, tabelas e CSV |

## 4. Modelo de dados legado (Supabase/Postgres)

### `products`

| Campo | Tipo | Observação |
|---|---|---|
| `id` | uuid PK | |
| `name` | text | |
| `price` | numeric | |
| `user_id` | uuid | dono |
| `created_at` | timestamptz | |

### `clients`

| Campo | Tipo | Observação |
|---|---|---|
| `id` | uuid PK | |
| `name` | text | |
| `phone` | text | máscara `(11) 91234-5678` |
| `shipping_method` | text | `Betel`, `Correios`, `Retirada Tatuí` |
| `payment_received` | boolean | etapa 1 |
| `product_ready` | boolean | etapa 2 |
| `label_generated` | boolean | etapa 3 |
| `product_posted` | boolean | etapa 4 |
| `tracking_finalized` | boolean | etapa 5 |
| `user_id` | uuid | dono |
| `created_at` | timestamptz | usado nos relatórios |

### `purchases`

| Campo | Tipo | Observação |
|---|---|---|
| `id` | uuid PK | |
| `client_id` | uuid FK → clients | |
| `product_id` | uuid FK → products | |
| `product_name` | text | **snapshot** do nome no momento da compra |
| `quantity` | int | |
| `unit_price` | numeric | **snapshot** do preço (editável no pedido) |
| `observations` | text | opcional |
| `user_id` | uuid | dono |

### `correios_shipping_details`

| Campo | Tipo |
|---|---|
| `id`, `client_id`, `user_id` | uuid |
| `cep`, `address`, `city`, `state` | text |
| `shipping_cost` | numeric |
| `package_height`, `package_length`, `package_width`, `package_weight` | numeric |

> No legado, `address` é uma concatenação de rua, número, complemento e bairro. Os campos separados **não são persistidos** (defeito §7).

### `betel_shipping_details`

| Campo | Tipo |
|---|---|
| `id`, `client_id`, `user_id` | uuid |
| `delivery_day` | text: `Segunda-feira`, `Terça-feira`, `Quarta-feira` |
| `delivery_date` | date |

### `client_files`

| Campo | Tipo |
|---|---|
| `id`, `client_id`, `user_id` | uuid |
| `file_name`, `file_path`, `file_type` | text |
| `file_size` | bigint |
| `created_at` | timestamptz |

Arquivos ficam no bucket `client_files`, caminho `<clientId>/<fileName>`; aceita `.pdf`, `.jpeg`, `.jpg`.

## 5. Regras de negócio

### R1 — Autenticação
Cadastro e login por e-mail/senha; sessão persistida; logout. Sem reset de senha, sem papéis.

### R2 — Produtos
CRUD. Nome com mínimo de 2 caracteres; preço maior que zero. Exclusão não deve corromper o histórico de compras (por isso o snapshot em `purchases`).

### R3 — Cadastro de cliente
Nome, telefone com máscara, método de envio e uma ou mais linhas de compra. O preço unitário é preenchido com o preço do produto, mas pode ser editado. Observações por item.

### R4 — Compras
Cada linha: produto, quantidade, preço unitário e observação. O total do cliente é `Σ(quantidade × preço unitário)`.

### R5 — Pipeline de status
Cinco etapas sequenciais e bloqueantes:

```text
paymentReceived → productReady → labelGenerated → productPosted → trackingFinalized
```

Uma etapa só pode ser marcada se a anterior estiver marcada. Ao salvar, se o cliente estiver concluído, navegar para `/finalizados`; caso contrário, para a tela do método de envio.

### R6 — Detalhes por método de envio
- **Betel**: dia da entrega (Segunda, Terça ou Quarta) e data da entrega.
- **Correios**: CEP, endereço, cidade, estado, custo de envio, dimensões (altura, comprimento, largura) e peso.
- **Retirada Tatuí**: sem dados adicionais.

### R7 — Comissão
Regra de negócio real: **8%** sobre o subtotal dos produtos. O frete **nunca** entra na base. As telas do legado exibem "10%" (label desatualizada) e, para Correios, subtraem o frete de uma base que nunca o incluiu (dupla penalização). A regra canônica da reescrita é: `comissão = 8% × Σ(quantidade × preço unitário)`.

### R8 — "Finalizado"
Definição canônica: **as 5 flags verdadeiras**. O legado é inconsistente: `getFinishedClients` e o CSV usam apenas as 3 últimas flags, enquanto as listas de ativos/pendentes usam as 5.

### R9 — Dashboard
- Total de produtos e de clientes.
- Vendas totais (soma de todas as compras).
- Envios finalizados e comissões.
- Por método de envio: total, pendentes, finalizados e percentual de conclusão.

### R10 — Relatórios
- Filtro por período sobre `created_at` (inclusivo; padrão: últimos 7 dias).
- Resumo: total de vendas, total de comissões e quantidade de clientes.
- Desempenho por método: clientes, total e comissão.
- Vendas por cliente: nome, telefone, método, quantidade de produtos, total, comissão, finalizado e data.
- Exportação CSV (no legado é feita no navegador) com colunas: `Nome, Telefone, Método de Envio, Total, Comissão, Finalizado, Data de Cadastro`.

### R11 — Anexos
Upload de PDF/JPEG/JPG por cliente, listagem e download. No legado o fluxo de upload está inacessível na prática (o `clientId` é indefinido na criação e a rota de edição não existe).

### R12 — Isolamento e exclusão
Toda query e mutation é filtrada por `user_id`. Cliente e produto podem ser excluídos (hard delete). Não há auditoria nem soft delete.

### R13 — Formatação
Valores em BRL (`Intl.NumberFormat('pt-BR')`), datas em pt-BR, interface responsiva.

## 6. Histórias de usuário e critérios de aceite

### US01 — Entrar e sair
- Cadastro com e-mail/senha; login devolve token; rotas privadas exigem autenticação; logout invalida a sessão.
- **Aceite**: credenciais inválidas → 401; senha nunca retorna na resposta; token expira.

### US02 — Gerenciar produtos
- Criar, listar, editar e excluir produtos.
- **Aceite**: nome vazio/curto e preço ≤ 0 → 400; exclusão não altera o histórico de compras.

### US03 — Cadastrar cliente com compras
- Cadastrar cliente com método de envio e N linhas de compra em uma única operação.
- **Aceite**: operação atômica (cliente + compras + detalhes de envio); produto inexistente → 400; total calculado corretamente.

### US04 — Editar cliente e compras
- Alterar dados, adicionar, editar e remover linhas de compra.
- **Aceite**: remoções persistem; sem compras órfãs; endereço preservado campo a campo.

### US05 — Avançar o pipeline
- Marcar etapas em ordem; não permitir pular.
- **Aceite**: etapa fora de ordem → 409/422; cliente concluído = 5 flags; atualização concorrente não perde dados.

### US06 — Envio Betel
- Dia da entrega restrito a segunda/terça/quarta e data obrigatória.
- **Aceite**: valores inválidos → 400; listagem por método retorna apenas pendentes.

### US07 — Envio Correios
- Endereço completo, custo e dimensões; comissão exclui frete.
- **Aceite**: campos obrigatórios validados; comissão não muda quando o frete muda.

### US08 — Retirada Tatuí
- Sem dados de envio adicionais.
- **Aceite**: payload com dados de outro método é rejeitado ou ignorado de forma documentada.

### US09 — Dashboard
- Totais e progresso por método, sempre do usuário autenticado.
- **Aceite**: números conferem com as listagens; usuário A não vê dados de B.

### US10 — Finalizados
- Lista de clientes com as 5 flags e comissão total.
- **Aceite**: comissão total = soma das comissões individuais.

### US11 — Relatórios
- Filtrar por período, ver resumo/tabelas e exportar CSV.
- **Aceite**: intervalo inclusivo; CSV com os mesmos números da tela; sem injeção de CSV.

### US12 — Isolamento
- Um usuário não pode ler nem alterar dados de outro.
- **Aceite**: acesso a ID de outro dono → 404 (preferível a 403 para não vazar existência).

### US13 — Anexos (opcional na v1)
- Enviar, listar e baixar PDF/JPEG/JPG por cliente.
- **Aceite**: tipo e tamanho validados; acesso restrito ao dono.

## 7. Defeitos do legado a corrigir

| # | Defeito | Impacto | Correção na reescrita |
|---|---|---|---|
| 1 | Edição de compras não persiste (`updateClient` só grava cliente e envio) | Perda de dados | Sincronizar compras na mesma transação (`orphanRemoval`) |
| 2 | Endereço concatenado; número/complemento/bairro viram `""` ao editar | Perda de dados | Colunas separadas no `@Embeddable` |
| 3 | Rota de edição de cliente inexistente; upload inacessível | Funcionalidade morta | Rota de edição explícita; upload após criar |
| 4 | Definição de "finalizado" diverge entre telas (3 vs 5 flags) | Números errados | 5 flags em todo lugar |
| 5 | Label "10%" vs código 8%; frete subtraído de base que não o incluía | Comissão errada | 8% sobre produtos; frete fora da base; testes |
| 6 | N+1 em clientes → compras → envio | Performance | `JOIN FETCH`/`@EntityGraph` |
| 7 | Sem reset de senha | Usabilidade | Opcional na Fase 3 |
| 8 | Credenciais Supabase hardcoded no frontend | Segurança | API única; segredos no servidor |
| 9 | Sem migrations, testes ou CI | Qualidade | Flyway, testes, GitHub Actions |
| 10 | Validação só no cliente | Dados inválidos | Bean Validation + regras no service |
| 11 | Hard delete sem auditoria | Histórico | Soft delete depois da v1 |
| 12 | Sem paginação/busca | Escala | Paginação e filtros na API |
| 13 | Duas sidebars/toggles no mobile | UI inconsistente | Limpar no frontend |

## 8. Decisões canônicas da reescrita

1. **Acesso ao banco só pela API** — o frontend não fala mais direto com o Postgres/Supabase.
2. **Finalizado = 5 flags verdadeiras.**
3. **Comissão = 8% do subtotal de produtos; frete nunca na base.**
4. **Status via endpoint dedicado** (`PATCH /clients/{id}/status`), com gating sequencial.
5. **Endereço em colunas separadas** (`street`, `number`, `complement`, `neighborhood`, `city`, `state`, `cep`).
6. **Escopo por dono** em todas as consultas.
7. **Snapshots** de nome e preço do produto nas compras.
8. **Relatórios e CSV no servidor.**
9. **IDs UUID; dinheiro `BigDecimal`; respostas em `ProblemDetail`.**
10. **Interface em pt-BR; código e API em inglês.**

## 9. Requisitos não funcionais

- Uma usuária por conta; volume baixo (centenas a poucos milhares de clientes/ano).
- Dados cabem folgadamente em um banco free tier (500 MB–1 GB).
- Aplicação responsiva (celular é o uso provável no dia a dia).
- Baixo custo: banco free, backend free/barato, frontend free.
- Sem tempo real, offline ou processamento pesado.
- LGPD: telefone e endereço são dados pessoais; acesso restrito, logs mínimos e backup.

## 10. Fora de escopo da v1

- Anexos (Fase 6), parse de pedidos por IA (opcional), reset de senha, papéis/permissões.
- Emissão de etiqueta, PDF, NF-e, estoque, pagamentos, notificações por e-mail/WhatsApp.
- Multi-loja, relatórios avançados, exportação Excel.

## 11. Migração de dados (se a cliente tiver dados reais)

- Exportar as tabelas do Supabase via `pg_dump` ou CSV.
- **Usuários não migram automaticamente** (Supabase Auth): recriar contas e forçar nova senha.
- Mapear strings: `Betel` → `BETEL`, `Correios` → `CORREIOS`, `Retirada Tatuí` → `TATUI`; `Segunda-feira` → `MONDAY`, etc.
- O endereço concatenado dos Correios não pode ser separado com certeza; guardar o valor bruto em um campo de observação/legado e pedir confirmação à cliente.
- Validar totais antes/depois da importação (soma de compras por cliente).
