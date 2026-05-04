# Development Workflow For AI Agents

Last updated: 2026-05-03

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

## Module Ownership Refactor Loop

When the user asks to split work by teammate/PBI module, treat it as a scoped refactor and product-boundary discussion, not as ordinary cleanup. The goal is to make each person's area easy to find while preserving running behavior.

Default to minimum-impact structural moves. Move files, packages, imports, and thin ownership entry points first; do not opportunistically rewrite working internals, split large helpers, duplicate business logic, or redesign state/query behavior unless the user explicitly approves that deeper refactor. If moving a service would require copying or reshaping a large working flow, prefer a `MODULE_FACADE` wrapper and record the deferred deep split.

In this project, "decoupling" means product/business ownership placement, not architecture beautification. The default action is to move already-working business files or methods out of highly mixed controllers/services into the module that owns the visible feature, then update imports, dependency injection, and callers so the old behavior still runs. The difficult part is deciding which module owns each visible feature; do not turn that decision into a broad code rewrite.

Use frontend-first tracing as the primary discovery path because it follows what users actually see:

```text
Vue route/page -> composable/API call -> public API path -> controller method -> service method -> repository/entity/shared dependency
```

Use global search only as the closing safety net: find missed callers, hidden historical entry points, unused implemented features, and ambiguous ownership candidates. When tracing reveals unused or product-unclear features, list them for discussion with the user as "add/keep/delete later" candidates instead of deleting or rewriting them immediately.

Once a module boundary has already been discussed and accepted, treat it as high-trust and low-change. Do not reopen or reshape confirmed modules unless there is concrete evidence from routes/API/tests that something is misplaced, or the user explicitly asks to revisit that boundary.

### Service Ownership Rules

Module splitting is allowed to go beyond controllers when the service boundary can be proven and verified. Use a frontend-first trace as the default map:

```text
Vue route/page -> composable/API call -> public API path -> controller method -> service method -> repository/entity/shared dependency
```

Then run global reference checks as a safety net, not as the main discovery method.

Service ownership categories:

- `MODULE_OWNED`: the business capability has a clear module/person owner. Place it under `backend/src/main/java/com/cpt202/backend/moduleX/service/`. Other modules may call this service when they need that owned capability, but ownership remains with module X.
- `MODULE_FACADE`: the module needs a clear API but the underlying state machine is still shared or risky. Place a thin service/facade in the module package and delegate to the shared service while preserving behavior.
- `TRUE_SHARED`: infrastructure or genuinely cross-module business logic with no clear single owner. Keep it in shared packages and document why it is shared.

Do not put every cross-module caller into shared by default. Shared code should stay small and intentional; if a business capability has an owner, prefer owner-module service plus documented cross-module calls.

Use this loop before any formal module split:

1. Discuss the module boundary with the user before moving files. List the features included in this module, the features explicitly excluded, and any ambiguous features that need a decision.
2. During that discussion, identify code or behavior that may be discarded, simplified, or completed later. Do not delete or rewrite it automatically unless it is separately classified as safe under the cleanup rules.
3. Map the current implementation: frontend routes/views/components/API helpers/stores, backend controllers/services/DTOs/entities/repositories/tests, and any seed/runtime/database dependencies.
4. Prefer a visible per-module frontend folder such as `frontend/cpt202-frontend/src/views/moduleX/` for that module's pages, dialogs, and local API helpers when they are owned by one module.
5. Prefer a visible per-module backend package such as `backend/src/main/java/com/cpt202/backend/moduleX/`, with subpackages like `controller/` and `service/`, for that module's owned backend entry points and logic.
6. Keep shared entities, repositories, DTOs, utilities, and policies in shared locations unless there is a clear ownership reason and verification plan for moving them. For services, classify them as `MODULE_OWNED`, `MODULE_FACADE`, or `TRUE_SHARED` before deciding where they live.
7. Keep role boundaries clear. Student, teacher, and admin behavior should use role-specific controllers/services when their workflows differ; shared helpers are acceptable only when they remove real duplication without hiding role-specific rules.
8. Move one module at a time. Do not combine module splitting with unrelated frontend cleanup, backend cleanup, database redesign, or runtime-data changes.
9. Preserve public API paths and business behavior by default. Changing endpoints, database structure, or workflow rules requires explicit user approval for that pass.
10. Verify with the business flow affected by the module. For docs-only module planning, run a diff/status sanity check; for code movement, run build/compile plus focused tests or smoke tests where available.
11. Update memory after the pass with the module boundary, new folder/package paths, verification, deferred cleanup candidates, and remaining risks.

## Incremental Cleanup Guardrails

When reducing project weight or deleting old code, work in small reversible passes. Plans are allowed to change as new evidence appears; these guardrails are more important than any single cleanup plan.

- Delete one topic per pass, such as unused frontend views, retired backend endpoints, old mock data, or generated artifacts. Do not mix unrelated frontend, backend, database, and document cleanup in one pass.
- Prove a file is unused before deleting it. Check routes, imports, API calls, tests, seed data, database/entity references, and `ai_memory/long_term.md` cautions.
- Prefer archive or delay over deletion when there is meaningful uncertainty. If the evidence is not strong enough, mark the item as `DEFER` in the cleanup notes instead of guessing.
- Delete runtime entry points before database structures. Pages, routes, controllers, services, DTOs, and tests can be retired before considering entity/table removal.
- Treat database files, uploads, seed data, and current H2 schema as high-risk. Do not delete `backend/data/appdb.mv.db`, `backend/uploads/`, or active entities unless the user explicitly approves the exact change.
- If a generated or non-business artifact should be kept locally while removed from Git, copy it into ignored `_local_artifacts/<topic>/` before removing the tracked original. Use this only for generated logs, smoke outputs, temporary reports, screenshots, and experiment artifacts; do not move active business code, active test source, scripts, runtime databases, uploads, or seed data there.
- Keep every cleanup pass independently verifiable. Frontend cleanup should run `npm.cmd run build`; backend cleanup should run `mvn -DskipTests compile`; flow changes should also run the relevant focused integration or smoke tests.
- Keep git rollback simple. Before each pass, inspect `git status --short`; after each successful pass, the user may create a commit as a recovery point before the next pass.
- If a cleanup assumption changes, update the handoff note with what was originally believed, what was found, and whether the item is now deleted, archived, preserved, or deferred.
- Do not optimize for a perfectly clean repository at the cost of the final demo. Running, explainable behavior is more important than aggressive deletion.
- Multiple AIs may execute cleanup sequentially. Each AI must reread the memory files, current cleanup notes, and `git status --short`; previous cleanup plans are suggestions, not binding truth.

## Database Structure Clarity Guardrails

When the user asks for database slimming, database redesign, or database cleanup in this project, do not assume the goal is deleting frontend-visible features. The durable goal is to make the database easier to understand, explain, and divide by teammate/Module ownership while preserving approved product behavior unless the user explicitly approves removing that behavior.

Use these rules before proposing or implementing database changes:

- Preserve features already visible in active frontend routes unless the user explicitly says that feature can go. Do not classify a table as removable just because it is non-core or "engagement-like"; first trace the visible page, API, service, entity, seed data, and tests.
- Treat table count as a secondary metric. A good cleanup may keep the same table count or even add one table if it separates mixed responsibilities into clearer module-owned boundaries.
- Prefer product-boundary restructuring over blind deletion. For example, if `PROJECT` stores both core project hall fields and Past Showcase display fields, consider a module-owned extension/profile table instead of deleting the Showcase behavior.
- Classify every table or field before action:
  - `CORE_SHARED`: central state used by multiple modules, such as project identity, applications, accounts, or membership.
  - `MODULE_EXTENSION`: data owned by one visible module or product surface, such as Showcase display metadata or BrowseProjects favorites.
  - `RETIRED_LEGACY`: old routes/entities/fields with no active frontend/API owner and safe retirement evidence.
  - `PRODUCT_OPTIONAL`: active but non-essential behavior that needs explicit product approval before removal.
  - `UNKNOWN`: keep and audit further.
- For splits, define the source and target ownership in plain product terms: which Module owns the new table/fields, which existing APIs continue to serve the same frontend pages, and which shared table remains the stable identity anchor.
- For merges, prove both sides have the same lifecycle and owner. Do not merge tables merely because they are small; mixed lifecycle tables make Module handoff harder.
- For field removal, prove the field has no active writer, reader, seed/demo dependency, or report/demo meaning. If the field is merely misplaced, migrate it to the clearer owner instead of deleting it.
- Update `ai_memory/database_structure_current.md` after any approved schema/entity change with both the physical table map and the Module/product ownership meaning.

Cleanup candidates should be classified before action:

- `A_SAFE_DELETE`: clearly unused and low risk after checks.
- `B_ARCHIVE_OR_DELETE_LATER`: inactive but potentially useful as reference.
- `C_KEEP_REFACTOR`: active code that is too large or tangled, such as a long service or view.
- `D_DATABASE_OR_RUNTIME_RISK`: database/runtime/seed/upload material; audit only until explicitly approved.
- `E_UNKNOWN`: not enough evidence; keep and investigate later.

## Autonomous Cleanup Loop

Cleanup automation in this repository means automating the process and evidence gathering, not blindly trusting deletion decisions. Agents may continue small cleanup passes without asking for approval each time when the candidate is `A_SAFE_DELETE`; they must stop and ask when a candidate is reference-like, runtime/database-related, or uncertain.

Use this loop for each autonomous cleanup pass:

1. Observe: read current memory and run `git status --short`.
2. Pick one topic only: for example one unused view family, one old mock-data family, one reference folder, or one generated-artifact group.
3. Prove unused: check router entries, imports, API calls, tests, seed data, text references, and memory cautions.
4. Classify: mark the candidate as `A_SAFE_DELETE`, `B_ARCHIVE_OR_DELETE_LATER`, `C_KEEP_REFACTOR`, `D_DATABASE_OR_RUNTIME_RISK`, or `E_UNKNOWN`.
5. Act only on `A_SAFE_DELETE`: delete the scoped files and do not mix unrelated user changes.
6. Verify: run the matching verification command. Frontend cleanup requires `frontend/cpt202-frontend npm.cmd run build`; backend cleanup requires compile or focused tests; docs-only cleanup requires at least a diff/status sanity check.
7. Record: update `ai_memory/short_term.md` with the topic, files changed, evidence, verification, residual risk, and next candidate.
8. Commit: stage only the current pass and commit with a focused message such as `cleanup(frontend): remove unused ...`.
9. Re-check: run `git status --short` after commit. If dirty changes remain, identify whether they are user-owned, generated, or part of a deferred topic.

Automation levels:

- Level 1, rule-only automation: agents execute the loop manually with shell searches and judgment. This is the default minimum.
- Level 2, read-only audit automation: scripts may generate evidence matrices for candidate files or folders, but scripts must not delete source files. This is the preferred future improvement.
- Level 3, delete automation: do not use for source code. It may only be considered for clearly generated artifacts after separate user approval.

Evidence should be summarized as a small matrix before deletion when risk is non-trivial:

- `router`: active route target or not.
- `imports`: imported by active source or not.
- `api/tests/seed`: referenced by backend endpoints, tests, or seed/runtime setup or not.
- `memory caution`: mentioned as active, reference-only, keep, defer, or risky.
- `classification`: final cleanup class and reason.

When context is getting long, after several cleanup commits, or before switching to a riskier cleanup class, agents should seal the session: ensure memory is updated, run `git status --short`, commit any completed pass, and write a concise next-session handoff prompt instead of starting another deletion.

## Smoke Test Selection Rules

Do not treat build or compile as the only verification for every change. Build and compile prove that code still connects syntactically; complex business flows need a focused smoke test that exercises the affected state and role boundaries.

Before the final summary, state:

- impacted business flow or page group;
- verification chosen and why it matches the risk;
- verification result;
- any business smoke that was not run and the remaining risk.

Use this default mapping unless the current task card gives a better one:

- Docs, memory, and workflow-only changes: run a diff/status sanity check such as `git diff --check` for touched docs; no business smoke is required.
- Unrouted frontend or starter-file cleanup: run `frontend/cpt202-frontend npm.cmd run build`.
- Project Hall, Project Detail, and Favorites: run frontend build plus a focused hall smoke covering list load, search/filter, favorite/unfavorite, detail entry, and application entry visibility.
- Normal Application flow: run frontend build plus backend compile or focused tests, then smoke student apply -> teacher sees applicant -> teacher schedules interview -> student confirms/chooses slot -> teacher sends offer -> student accepts or rejects -> membership/withdrawal behavior is correct.
- Application state machine, Teacher Applications, or flow owner-service changes: run focused backend tests or API smoke for valid and invalid transitions across `PENDING`, interview-related statuses, `PROVISIONAL_ACCEPTED`, `ACCEPTED`, `REJECTED`, and `WITHDRAWN`.
- Second Round / supplementary recruitment: smoke admin opens global collection -> teacher opens an underfilled project -> student submits second-round preference -> teacher directly accepts/rejects -> `ProjectMember` and ordinary unfinished applications are updated correctly; accepted students must not be able to join another project.
- Workspace, exit requests, closure, and Showcase: smoke accepted-student Workspace entry, teacher Workspace entry, exit request approve/reject, poster/summary save, publish/private decision, evaluation opening, project detail visibility, and Showcase visibility.
- Admin changes: smoke the affected admin page/action and at least one downstream student or teacher effect. Admin UI-only checks are not enough when the action changes flow state.
- Entity, enum, seed data, or database-impacting changes: do not rely on build alone. Identify affected tables/status values/pages and run at least one focused backend or API smoke, or stop and explain why it cannot be safely run.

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
