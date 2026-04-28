# Short-Term Memory

Last updated: 2026-04-28

This file is the current handoff board. Update it after meaningful work.

## Current State

- First cleanup pass has moved low-risk inactive material into `_archive_candidates/2026-04-28-safe-pass/`.
- Active source paths were preserved.
- Frontend build passed after cleanup.
- Backend compile passed after cleanup using cached Maven outside the sandbox.
- Root `AGENTS.md` now points to this `ai_memory/` folder.

## Recent Changes

- 2026-04-28: Created `ai_memory/` with long-term memory, short-term memory, development workflow, and legacy document status.
- 2026-04-28: Replaced root `AGENTS.md` with a short entry point that tells agents what to read first.
- 2026-04-28: Confirmed `工作流指挥文件/fixbug.md` and `工作流指挥文件/开发AI任务单模板.md` are active workflow documents.
- 2026-04-28: User moved the active workflow files into `工作流指挥文件/`; memory paths were updated to match.
- 2026-04-28: Confirmed `CURRENT_TASK.md` is stale for Student Dashboard Decoupling; split endpoints and composables already exist.
- 2026-04-28: Moved archive candidates into `_archive_candidates/2026-04-28-safe-pass/`.

## Open Work

- Decide whether to keep or delete `_archive_candidates/2026-04-28-safe-pass/`.
- Decide whether old root agent files should be moved to an archive folder after the new memory system is accepted.
- Decide whether to remove tracked `node_modules/`, `dist/`, and `target/` in a second cleanup pass.
- Review remaining usage of `useStudentDashboard.js` before shrinking or deleting the old dashboard aggregate endpoint.

## Known Dirty/Generated State

- `backend/data/appdb.mv.db` and `backend/data/appdb.lock.db` may be modified by local backend runs.
- Git status currently includes many deletions from cleanup and new files under `_archive_candidates/`.
- The user manually moved some files after cleanup; always re-check actual paths before editing.

## Next Recommended Step

Use this memory system for the next real development task. If it works well, then clean old root Markdown files in a separate pass.
