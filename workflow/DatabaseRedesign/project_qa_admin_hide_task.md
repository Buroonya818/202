# Project Q&A Admin Hide Task

Date: 2026-05-03

This is the implementation handoff for the next AI session. It turns the latest product discussion into a narrow development task.

## Ready-To-Paste Prompt

Please read `AGENTS.md`, then `ai_memory/README.md`, `ai_memory/long_term.md`, `ai_memory/short_term.md`, `ai_memory/development_workflow.md`, and this file:

`workflow/DatabaseRedesign/project_qa_admin_hide_task.md`

Implement the approved project Q&A moderation change only:

- Keep the official Q&A business on project detail pages, backed by `PROJECT_QUESTION`.
- Add a small hidden flag to `PROJECT_QUESTION`, defaulting to visible.
- Student/teacher/public project-detail Q&A views must only show non-hidden questions.
- Admin Q&A moderation must become project-level Q&A management over `PROJECT_QUESTION`.
- Admin can hide a Q&A item only.
- Do not add report buttons.
- Do not let admin edit, delete, answer, or restore Q&A in this pass.
- Do not touch Workspace or Past Showcase / Showcase database logic.
- Do not remove `QA_POST` / Support pages in this same pass unless the user explicitly expands scope.

Use existing project patterns, keep public student/teacher behavior as unchanged as possible, add focused backend coverage, run backend compile/tests and frontend build, then update memory.

## Product Decision

The product has only one approved Q&A business:

```text
Student asks on a concrete project detail page
-> the project supervisor answers
-> everyone can see the public Q&A under that same project
```

This maps to the current `PROJECT_QUESTION` table and Module 8 project-detail Q&A flow.

The old Support/forum-style Q&A is not the intended product flow:

- `/student/support`
- `/teacher/support`
- `/api/qa/posts`
- `QA_POST`
- current admin `Q&A Moderation` over flagged `QA_POST`

Those are legacy cleanup candidates, but the first implementation pass should not delete them unless the user explicitly asks for that wider cleanup.

## Approved Scope

### Data Model

Add one small boolean-style field to `ProjectQuestion`:

```text
hidden / isHidden
default: false
meaning: admin has hidden this Q&A from normal project-detail views
```

Do not add a new moderation table. Do not add report state. Do not add hidden reason, hidden by, or hidden time in this pass unless implementation needs it for an existing project pattern.

### Student / Teacher Project Detail

Keep the current visible Q&A experience:

- students can submit questions as before;
- project supervisors can answer as before;
- everyone can read public Q&A as before;
- no report button;
- no moderation status label;
- no "hidden content" placeholder.

The only behavioral change is that hidden Q&A items disappear from normal project-detail Q&A lists.

### Admin

Change admin Q&A moderation semantics from old forum moderation to project-level Q&A control.

Recommended admin behavior:

1. Admin enters the existing `/admin/qa-moderation` route.
2. The page is renamed in UI copy to `Project Q&A` or a concise Chinese equivalent.
3. Admin can select/search a concrete project.
4. Admin sees that project's Q&A list.
5. For non-hidden Q&A, admin has one action: `Hide`.
6. After hiding, the item is no longer returned to student/teacher/public project-detail Q&A.
7. Hidden rows may still be visible to admin as read-only records, marked as hidden, but admin should not get a restore action in this pass.

## Non-Goals

Do not implement these in this pass:

- student report button;
- teacher report button;
- flagged queue;
- pending review state;
- admin editing student questions;
- admin editing teacher answers;
- admin answering questions;
- hard delete / physical delete;
- restore/unhide;
- separate moderation audit table;
- changes to Workspace tables or Workspace behavior;
- changes to Past Showcase / Showcase tables or behavior;
- full deletion of `QA_POST`, `/api/qa/posts`, `/student/support`, or `/teacher/support` unless the user separately approves a cleanup pass.

## Suggested Backend Shape

Follow the existing code before finalizing names. Likely areas:

- `backend/src/main/java/com/cpt202/backend/entity/ProjectQuestion.java`
- `backend/src/main/java/com/cpt202/backend/repository/ProjectQuestionRepository.java`
- `backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java`
- `backend/src/main/java/com/cpt202/backend/module9/controller/AdminController.java`
- `backend/src/main/java/com/cpt202/backend/module9/service/AdminPolicyService.java`
- admin DTOs under `backend/src/main/java/com/cpt202/backend/dto/admin/`

Suggested endpoint shape, if it fits existing patterns:

```text
GET   /api/admin/projects/qa
GET   /api/admin/projects/{projectCode}/questions
PATCH /api/admin/projects/{projectCode}/questions/{questionId}/hide
```

The exact endpoint names can follow local style, but keep them under `/api/admin/...` because this is an admin-only capability.

Public project-detail Q&A reads should filter hidden records server-side. Do not rely on frontend filtering for normal users.

## Suggested Frontend Shape

Likely areas:

- `frontend/cpt202-frontend/src/views/module9/admin/AdminQaModerationView.vue`
- `frontend/cpt202-frontend/src/views/module9/admin/useAdminDashboard.js`
- `frontend/cpt202-frontend/src/views/module9/admin/AdminDashboard.vue`
- `frontend/cpt202-frontend/src/views/module8/shared/StudentProjectDetailView.vue`

Admin UI should stay simple and operational:

- project search/select area;
- Q&A list for the selected project;
- one `Hide` action for visible Q&A;
- hidden rows shown as read-only if included in the admin response;
- no cards-within-cards redesign work beyond what is needed for clarity.

Student/teacher project detail UI should need little or no visible change.

## Verification

At minimum:

1. Backend compile.
2. Focused backend test proving:
   - normal project Q&A list excludes hidden questions;
   - admin can hide a project question;
   - hidden question remains stored.
3. Frontend build.
4. If practical, manual or browser smoke:
   - create or use a project Q&A;
   - hide it as admin;
   - confirm student/teacher project detail no longer shows it.

After implementation, update:

- `ai_memory/short_term.md`
- `ai_memory/database_structure_current.md` because `PROJECT_QUESTION` will have a new field
- this task file or another workflow note if scope changes during implementation

## Important Boundary

This task intentionally improves the official Q&A flow first. Legacy Support/QaPost cleanup should be a separate pass after this works, because deleting old routes/controllers/entities is a different risk category.
