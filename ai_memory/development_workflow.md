# Development Workflow For AI Agents

Last updated: 2026-04-28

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
