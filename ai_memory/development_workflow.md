# Development Workflow For AI Agents

Last updated: 2026-05-01

This file explains how AI agents should be used in this project.

## Two-Stage Team Workflow

The usual process is:

1. The user orally describes a bug, feature, or desired behavior.
2. A documentation AI turns that oral requirement into Phase 1 and Phase 2 planning documents.
3. A development AI implements only after reading the approved task card.
4. A verification AI or the same development AI runs checks and reports results.

## Active Workflow Documents

- `工作流指挥文件/fixbug.md`: main legacy-code rescue workflow.
- `工作流指挥文件/开发AI任务单模板.md`: task-card template used to convert oral requirements into a concrete implementation brief.

If PowerShell displays the Chinese filename incorrectly, locate it from the repo root by listing `*AI任务单模板*.md`.

## Documentation AI Rules

When the user asks for planning, requirement sorting, or task-card creation:

- Do not edit source code.
- Use the user's words as the primary source.
- Separate confirmed business rules from implementation guesses.
- Mark missing information as `TODO_CONFIRM`.
- Produce Phase 1 analysis and Phase 2 task/blueprint documents if the task follows `工作流指挥文件/fixbug.md`.
- Do not invent database fields, enum states, or API contracts.

## Development AI Rules

When implementing:

- Read `ai_memory/README.md`, `long_term.md`, `short_term.md`, and this file first.
- Check `git status --short`.
- Read the task card and relevant source code before editing.
- Keep changes inside the approved scope.
- If the required change exceeds scope, stop and report `TODO_SCOPE`.
- Prefer existing project patterns over new abstractions.
- Do not move active paths unless the task explicitly requires it.
- Do not revert unrelated dirty changes.

## Incremental Cleanup Guardrails

When reducing project weight or deleting old code, work in small reversible passes. Plans are allowed to change as new evidence appears; these guardrails are more important than any single cleanup plan.

- Delete one topic per pass, such as unused frontend views, retired backend endpoints, old mock data, or generated artifacts. Do not mix unrelated frontend, backend, database, and document cleanup in one pass.
- Prove a file is unused before deleting it. Check routes, imports, API calls, tests, seed data, database/entity references, and `ai_memory/long_term.md` cautions.
- Prefer archive or delay over deletion when there is meaningful uncertainty. If the evidence is not strong enough, mark the item as `DEFER` in the cleanup notes instead of guessing.
- Delete runtime entry points before database structures. Pages, routes, controllers, services, DTOs, and tests can be retired before considering entity/table removal.
- Treat database files, uploads, seed data, and current H2 schema as high-risk. Do not delete `backend/data/appdb.mv.db`, `backend/uploads/`, or active entities unless the user explicitly approves the exact change.
- Keep every cleanup pass independently verifiable. Frontend cleanup should run `npm.cmd run build`; backend cleanup should run `mvn -DskipTests compile`; flow changes should also run the relevant focused integration or smoke tests.
- Keep git rollback simple. Before each pass, inspect `git status --short`; after each successful pass, the user may create a commit as a recovery point before the next pass.
- If a cleanup assumption changes, update the handoff note with what was originally believed, what was found, and whether the item is now deleted, archived, preserved, or deferred.
- Do not optimize for a perfectly clean repository at the cost of the final demo. Running, explainable behavior is more important than aggressive deletion.
- Multiple AIs may execute cleanup sequentially. Each AI must reread the memory files, current cleanup notes, and `git status --short`; previous cleanup plans are suggestions, not binding truth.

Cleanup candidates should be classified before action:

- `A_SAFE_DELETE`: clearly unused and low risk after checks.
- `B_ARCHIVE_OR_DELETE_LATER`: inactive but potentially useful as reference.
- `C_KEEP_REFACTOR`: active code that is too large or tangled, such as a long service or view.
- `D_DATABASE_OR_RUNTIME_RISK`: database/runtime/seed/upload material; audit only until explicitly approved.
- `E_UNKNOWN`: not enough evidence; keep and investigate later.

## Required Source Reading

For backend work, inspect at least:

- controller endpoint
- service method
- DTO request/response
- entity and repository
- tests or seed data if behavior depends on data

For frontend work, inspect at least:

- router entry
- view component
- composable/API helper
- store if user/session state is involved
- imported CSS or assets if layout may be affected

For cross-role flow work, inspect student, teacher, and admin behavior together.

## Handoff Update Rules

After meaningful work, update `ai_memory/short_term.md` with:

- date
- task name
- files changed
- verification run
- remaining risks
- next recommended step

Only update `ai_memory/long_term.md` when a stable project rule, structure, or convention changes.
