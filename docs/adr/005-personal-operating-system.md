# ADR 005 — Domínio do Personal Operating System

- Status: Proposed
- Date: 2026-12-13
- Issue: #402
- Parent: #242
- Relacionados: ADR 002 (modelo de domínio), ADR 003 (Plano → Programação → Rota → Execução), ADR 004 (arquitetura de IA)

## Contexto

As issues #389–#401 ampliam o Super Planner de "o que faço agora?" para um ciclo completo de vida: áreas, objetivos, hábitos, carga da semana, revisão e um agente que adapta a rotina. Sem um modelo comum, cada feature tende a criar sua própria noção de área, progresso e histórico, e a IA passa a depender de dados espalhados.

O domínio atual já cobre parte disso (`LifeArea`, `Goal`, `Habit`, `HabitDay`, `WeeklyCapacityEstimator`, `WeeklyReview`, `Finance`, `UserPreference`, `ActivityExecution`), mas `LifeArea` e `Goal` são finos e não se ligam ao resto.

## Decisão

Organizar o produto em torno de um ciclo explícito, onde cada etapa tem um dono determinístico e a IA só atua sobre dados estruturados:

```text
Contexto → Objetivos → Planejamento → Execução → Feedback → Aprendizado → Adaptação
```

### Módulos (pacotes em `domain`)

| Módulo | Responsabilidade | Base existente |
|--------|------------------|----------------|
| `life` | Áreas da vida e intenção (evoluir, manter, recuperar) | `LifeArea` |
| `goals` | Objetivos por área, prazo, prioridade, marcos e progresso | `Goal`, `Milestone` |
| `habits` | Hábitos com meta, unidade e registros | `Habit`, `HabitDay` |
| `planning` | Capacidade, semana, rota e próxima ação | `PlanningEngine`, `WeeklyCapacityEstimator`, `OrganizeWeekProposal` |
| `execution` | Planejado × realizado | `ActivityInstance`, `ActivityExecution` |
| `review` | Check-in semanal, notas por área e resumo | `WeeklyReview`, `BuildReviews` |
| `learning` | Padrões e preferências com evidência | `UserPreference`, `LearnActivityDurations` |
| `ai` | Contratos e clientes do gateway | `domain/ai` |

Áreas específicas (finanças, sono, estudo, carreira) são **extensões** que se ligam a `life` e `goals`; não definem seu próprio conceito de área ou progresso.

### Entidades principais

- `LifeArea`: `id`, `name`, `colorKey`, `intent` (`EVOLVE`, `MAINTAIN`, `RECOVER`), `order`, `archived`.
- `Goal`: `id`, `areaId` (obrigatório, uma área só), `title`, `description`, `horizon` (trimestre/semestre), `dueDate`, `priority`, `progress`.
- `Habit`: ganha `areaId`, `target` (quantidade + unidade + frequência) e `active`; `HabitDay` continua sendo o registro.
- `WeeklyCheckIn`: semana, respostas do check-in, nota 1–5 por área ativa.
- `Task`, `Habit` e `Routine` mantêm `goalId` opcional; a área é derivada do objetivo quando houver.

### Eventos de domínio

Eventos são fatos imutáveis que alimentam revisão e aprendizado, sem que módulos chamem uns aos outros diretamente:

- `GoalCreated`, `GoalProgressChanged`
- `HabitLogged`
- `ActivityCompleted`, `ActivityDeferred`, `ActivitySkipped`
- `WeekPlanned`, `WeekReviewed`
- `PreferenceConfirmed`, `PreferenceRejected`

### O que permanece determinístico

- calendário, disponibilidade, deslocamento e duração;
- cálculo de capacidade e carga da semana;
- progresso de objetivos e sequências de hábitos;
- validação e aplicação de qualquer mudança no plano;
- agregações da revisão semanal.

### O que a IA faz

Conforme ADR 004, a IA interpreta, propõe e explica:

- transformar linguagem natural em rascunhos estruturados;
- propor organização da semana a partir de objetivos e carga já calculados;
- apontar padrões a partir de eventos e agregações recebidos (#400);
- sugerir preferências, que só valem depois de confirmadas pelo usuário (#355).

O agente de #399 é uma composição desses contratos: lê contexto montado pelo domínio, propõe, recebe feedback e propõe de novo. Ele nunca grava estado; toda aplicação passa pelos use cases com confirmação.

### Contratos app ↔ AI Gateway

- Mantém `schemaVersion` e o princípio "IA propõe, `PlanningEngine` valida, usuário decide".
- O contexto enviado é mínimo e montado por `PlannerAiContextBuilder`: IDs, títulos e fatos agregados, nunca o histórico bruto.
- Novos contratos (`insights` da revisão, agente) seguem o padrão dos existentes: IDs devem ser do domínio, evidências devem ser as enviadas, mudanças exigem confirmação.

## Consequências

- `LifeArea` e `Goal` precisam de migração no Room (#389) antes de qualquer painel (#390, #401).
- Finanças, sono, estudo e carreira passam a reutilizar área, objetivo e hábito em vez de modelos próprios de progresso.
- Revisão e aprendizado dependem de eventos; os use cases que concluem, adiam ou pulam atividades passam a publicá-los.
- O teste de cada módulo segue o contrato de #403: regras determinísticas com testes de domínio, IA com testes de contrato e fixtures fixas.

## Não decidido

- persistência dos eventos (tabela própria ou derivada das execuções);
- sincronização entre dispositivos;
- quais áreas específicas entram no produto para outras pessoas (depende de #291).
