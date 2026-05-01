# Legacy And Root Document Status

Last updated: 2026-05-01

This file explains how to treat older Markdown documents in the root directory.

## Active

- `AGENTS.md`: root entry point. It should stay short and point to `ai_memory/`.
- `工作流指挥文件/fixbug.md`: active workflow file.
- `工作流指挥文件/开发AI任务单模板.md`: active task-card template used with `工作流指挥文件/fixbug.md`.
- `README.md`: useful for user-facing setup, but verify against code if behavior matters.

## Useful But Not Authoritative

- `PROJECT_OVERVIEW.md`: useful overview, may be stale. Verify current pages, routes, and backend behavior in code.
- `database.md`: historical database design notes. Do not use as authoritative; current database structure is summarized in `ai_memory/database_structure_current.md` and active entities.
- `database_schema.md`: historical schema reference. Do not use as authoritative; it is behind current Workspace/outcome tables, constraints, and status semantics.
- `AGENT_QUICKSTART.md`: useful older source-read summary, but superseded by `ai_memory/long_term.md` for startup order.

## Superseded By ai_memory

- `AGENT_COLLABORATION.md`: older collaboration rules. Use `ai_memory/development_workflow.md` and `short_term.md`.
- `AGENT_STATUS_BOARD.md`: old status board. Use `ai_memory/short_term.md`.
- `CURRENT_TASK.md`: stale. Its Student Dashboard Decoupling task is already mostly implemented.

## Reference Only

- `_archive_candidates/`: removed on 2026-05-01. If restored later, treat it as cleanup archive only and do not treat its contents as active implementation.
- historical workflow folders or restored documents unless the user explicitly points to them.

## Future Cleanup Suggestion

After the team accepts `ai_memory/`:

1. Keep `AGENTS.md`, `README.md`, and `PROJECT_OVERVIEW.md` in the root, and keep active workflow files under `工作流指挥文件/`.
2. Move superseded agent files into an archive folder.
3. Keep database docs only if the team still reads them; otherwise archive them after confirming entities/schema are enough.
