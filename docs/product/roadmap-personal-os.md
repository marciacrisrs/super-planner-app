# Roadmap — Super Planner como Personal Operating System

- Data: 2026-12-13
- Parent: #242
- Escopo: issues abertas em `super-planner-app` e `super-planner-ai-gateway` em 13/12/2026

## Por que este documento

Em 25/09 entraram 15 issues novas (#389–#403) que levam o produto na direção de um "Personal Operating System": áreas da vida, objetivos, hábitos, revisão semanal, sono, finanças, carreira e um agente de planejamento. Elas convivem com o épico #242 (produto para outras pessoas), com as issues de IA (#353, #355, #356, #382) e com o CI quebrado desde 15/09.

Este roadmap ordena esse backlog por dependência real e aponta o que **já existe no código**, para evitar reimplementar.

## Regra de ordem

1. Nada de feature nova enquanto `main` estiver vermelho nos dois repositórios.
2. Modelo antes de tela: as telas de painel (#390, #401) consomem dados que ainda não existem.
3. IA por último em cada trilha: a IA interpreta contexto estruturado; sem o contexto, não há o que interpretar (ADR 004).

## Fase 0 — Base estável

| Item | Situação | O que falta |
|------|----------|-------------|
| CI do gateway | PR #42 (gateway) | Revisar e mesclar |
| CI do app — lock KSP | PR #407 | Confirmar no CI do PR e mesclar |
| CI do app — cobertura | PR #408 (mínimo 57%, sobe aos poucos) | Mesclar; subir o mínimo a cada ganho |
| PRs parados | 10 no app, 12 no gateway | Decidir merge automático (#381, #385, #388; gateway #23, #30, #36) e limpar duplicados |
| #387 / gateway #35 — ruleset do `main` | Aberta | Fazer depois de decidir o merge automático |
| #403 — contrato de TDD para features com IA | Aberta | Base para todas as fases seguintes |

## Fase 1 — Fundação do domínio

| Issue | Já existe | O que falta |
|-------|-----------|-------------|
| #402 — Arquitetura do Personal OS | ADR 001–004 | ADR 005 (proposto em PR separado) |
| #389 — Áreas da vida e objetivos | `LifeArea` (id, nome, cor), `Goal` (id, título), `Milestone`, tela `contexto/LifeAreaScreen` | Intenção da área (evoluir, manter, recuperar), arquivar/reordenar; `Goal` com área, prazo, prioridade e progresso |
| #391 — Hábitos e métricas por área | `Habit`, `HabitDay`, `CompleteHabit`, tela `habits` | Área do hábito, meta/unidade, ativo/inativo, progresso da semana e sequência |

## Fase 2 — Semana e dia

| Issue | Já existe | O que falta |
|-------|-----------|-------------|
| #397 — Carga da semana | `WeeklyCapacityEstimator`, `CapacityTradeoff`, `LowCapacityPlanner` | Incluir hábitos, objetivos, estudo e descanso no cálculo |
| #398 — Planejamento semanal por contexto | `OrganizeWeekProposal`, `ApplyWeekOrganization`, gateway `organize-week` | Usar objetivos e carga (#389, #397) como entrada |
| #392 — Revisão semanal e check-in | `WeeklyReview`, `BuildReviews`, tela `review` | Perguntas do check-in, nota 1–5 por área, resumo persistido |
| #401 — Painel do dia | Telas `agora`, `next`, `meudia`; `ContextualNextAction` | Agrupar essencial / importante / opcional e mostrar capacidade restante |
| #390 — Painel da vida | — | Depende de #389, #391 e #392 |

## Fase 3 — Áreas específicas

| Issue | Já existe | O que falta |
|-------|-----------|-------------|
| #394 — Finanças | `Finance` (conta, transação, contas a pagar, orçamento, meta), tela `financas` | Comparação mês a mês e indicadores |
| #393 — Sono e descanso | `Leisure`, tela `lazer` | Registro de sono e energia, média e tendência |
| #396 — Estudos e leitura | — | Modelo novo; pode reusar hábito com unidade (#391) |
| #395 — Carreira | `Goal`, `Milestone` | Frentes e próximos passos sobre o modelo de objetivos (#389) |

## Fase 4 — IA

| Issue | Já existe | Depende de |
|-------|-----------|------------|
| #382 — Integrar contratos avançados do gateway | Clientes `NextActionGatewayClient`, `OrganizeWeekGatewayClient` | Gateway #25–#28 (PR #29 fecha #25 e avança #26–#28) |
| #353 — Planejado × realizado | `ActivityExecution`, `LearnActivityDurations` | Fase 0 |
| #355 — Memória de preferências | `UserPreference`, `ManageUserPreference` | #353 |
| #356 — Simular cenários | `SimulatePlanningScenario`, `PlanningScenario` | Gateway #27 |
| #400 — Insights da revisão semanal | — | #392 e gateway `insights` |
| #399 — Agente de planejamento | — | Tudo acima; é o último passo |

## Validação de produto (em paralelo)

- #291 — pesquisa com mulheres 30+.
- #260 — experimento beta com 5–10 pessoas.

Há uma tensão a decidir: #389–#396 descrevem um sistema muito pessoal (sono, finanças, carreira), enquanto #242 e #291 miram um produto para outras pessoas. A pesquisa de #291 é o que deve dizer quais áreas da Fase 3 entram no produto e quais ficam como uso pessoal.

## Gateway — limpeza sugerida

- #1 (Organize sua semana): o endpoint e o serviço já existem com testes; conferir os critérios e fechar.
- #25: será fechada pelo PR #29 quando ele for mesclado.
