---
name: legacy-parity
description: Compara o comportamento do novo backend com o sistema legado React/Supabase e produz uma matriz de paridade, apontando divergências, bugs corrigidos e lacunas. Usar após implementar uma funcionalidade e antes de releases.
---

# Skill: checagem de paridade com o legado

## Quando usar

- Ao concluir uma feature que já existia no legado.
- Antes de considerar a v1 pronta ou de entregar para a cliente.
- Quando houver dúvida sobre "como era antes".

## Fontes

- Funcional: `docs/legacy-feature-spec.md` (vence em caso de divergência).
- Código legado: `../controle-papelaria/venda-facil-control/`.
- Mapa rápido:
  - Rotas: `src/App.tsx`
  - Modelos: `src/models/types.ts`
  - Estado/queries: `src/context/AppContext.tsx`
  - Cliente/form/status: `src/components/clients/ClientForm.tsx`, `ClientDetails.tsx`
  - Dashboard: `src/components/dashboard/`
  - Relatórios: `src/pages/ReportsPage.tsx`
  - Auth: `src/context/AuthContext.tsx`, `src/pages/AuthPage.tsx`
  - Anexos: `src/components/clients/ClientFilesUpload.tsx`, `ClientFilesList.tsx`

## Processo

1. Liste as funcionalidades da feature na spec.
2. Para cada uma, inspecione o legado e o novo endpoint/teste.
3. Preencha a matriz:

| Funcionalidade | Legado | Novo backend | Status | Evidência |
|---|---|---|---|---|
| ... | ... | ... | Igual / Melhorado / Divergente / Faltando | arquivo:linha ou teste |

4. Classifique cada divergência:
   - **Intencional**: está em §8 da spec (ex.: finalizado = 5 flags, comissão 8% sem frete). Documente.
   - **Bug do novo**: crie teste de regressão e corrija.
   - **Bug do legado corrigido**: registre no changelog/README.
   - **Lacuna**: adicione ao roadmap ou confirme que está fora de escopo.
5. Rode os testes que provam os pontos críticos e cite os resultados.
6. Atualize a spec se a decisão canônica mudou (com aprovação).

## Pontos críticos (sempre verificar)

- Comissão 8%, frete fora da base.
- Finalizado = 5 flags.
- Status sequencial e bloqueante.
- Compras sincronizadas no update (sem perda).
- Endereço preservado campo a campo.
- Relatórios por período, totais e CSV.
- Isolamento por usuário.
- Regras de envio (Betel/Correios/Tatuí).

## Saída

Matriz de paridade + lista priorizada de lacunas (Alta/Média/Baixa) + testes executados. Não declare paridade sem evidência.
