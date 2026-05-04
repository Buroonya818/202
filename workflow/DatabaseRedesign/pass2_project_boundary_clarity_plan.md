# Pass 2 PROJECT Boundary Clarity Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `superpowers:subagent-driven-development` (recommended) or `superpowers:executing-plans` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the database structure clearer by Module/business boundary, especially around `PROJECT`, while preserving all currently visible frontend behavior.

**Architecture:** Keep `PROJECT` as the shared project identity and active project body. Move Module 8 Past Showcase-only display metadata into a one-to-one `PROJECT_SHOWCASE_PROFILE` extension if the implementation pass is approved. Keep `PROJECT_LIKE` as Module 8 Showcase interaction data and `FAVORITE_PROJECT` as Module 3 BrowseProjects/Favorites data.

**Tech Stack:** Spring Boot 3.5, Java 21, Spring Data JPA, H2 with `ddl-auto=update`, Vue 3, Vite, Element Plus, PowerShell verification commands.

---

## 1. Corrected Pass 2 Direction

Pass 2 is not an engagement-feature deletion pass.

The corrected goal is:

- keep current frontend-visible features;
- make table ownership explainable by Module/business boundary;
- split mixed responsibilities out of broad tables when that improves ownership clarity;
- remove only fields with strong evidence that they have no active product reader, writer, seed/demo meaning, or route/API responsibility.

Do not use the old idea of deleting favorites or likes as the starting point. Current evidence shows:

- `FAVORITE_PROJECT` is active Module 3 data for `/student/hall`, `/student/favorites`, `StudentTrackerView`'s favorites tab, `/api/browse-projects/student/favorites`, and legacy `/api/flow/student/favorites`.
- `PROJECT_LIKE` is active Module 8 data for `/student/showcase`, `/teacher/showcase`, `/api/flow/showcase/{projectCode}/like`, liked-only filtering, and like-count updates.
- Past Showcase is currently composed from `PROJECT`, `PROJECT_CLOSURE`, `PROJECT_MEMBER`, and `PROJECT_LIKE`.

## 2. Current Evidence To Trust

Frontend-visible ownership:

| Product surface | Active frontend files | Active backend owner | Database data |
| --- | --- | --- | --- |
| Module 3 BrowseProjects hall | `frontend/cpt202-frontend/src/views/module3/student/StudentHallView.vue` | `module3/controller/BrowseProjectsStudentController.java`, `module3/service/BrowseProjectsQuerySupport.java` | `PROJECT`, `FAVORITE_PROJECT`, `APPLICATION`, `PROJECT_MEMBER`, policy tables |
| Module 3 Favorites | `frontend/cpt202-frontend/src/views/module3/student/StudentFavoritesView.vue` | `module3/service/BrowseProjectsFavoriteService.java` | `FAVORITE_PROJECT`, `PROJECT` |
| Module 8 Past Showcase | `frontend/cpt202-frontend/src/views/module8/shared/SharedShowcaseView.vue` | `module8/controller/ShowcaseController.java`, `module8/service/ShowcaseService.java` | `PROJECT`, `PROJECT_CLOSURE`, `PROJECT_MEMBER`, `PROJECT_LIKE` |
| Module 8 Project Detail outcome | `frontend/cpt202-frontend/src/views/module8/shared/StudentProjectDetailView.vue` | `module8/service/ProjectDetailService.java` | `PROJECT`, `PROJECT_CLOSURE`, `PROJECT_QUESTION` |
| Module 8 Workspace outcome | `frontend/cpt202-frontend/src/views/module8/student/StudentWorkspaceView.vue`, `frontend/cpt202-frontend/src/views/module8/teacher/*Workspace*.vue` | `module8/service/WorkspaceService.java` | `PROJECT_CLOSURE`, `PROJECT_MEMBER`, `EVALUATION`, `PROJECT` compatibility poster field today |

Tests already proving the features are active:

- `backend/src/test/java/com/cpt202/backend/integration/browseprojects/BrowseProjectsSmokeIntegrationTest.java` covers favorite add/remove and legacy favorite compatibility paths.
- `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java` covers Showcase visibility, Showcase like/unlike, published/private poster behavior, and project-detail outcome visibility.

## 3. PROJECT Field Classification

Keep these fields in `PROJECT` as the core shared project body:

| Field | Product meaning | Boundary |
| --- | --- | --- |
| `project_code` | stable project identity and foreign-key anchor | `CORE_SHARED` |
| `title`, `description`, `keywords`, `topic_area`, `cycle_code` | project brief/search text | `CORE_SHARED` |
| `required_skills`, `tags` | project requirements and filtering tags | `CORE_SHARED` |
| `capacity`, `current_members`, `ra_positions` | project capacity/member count/application capacity display | `CORE_SHARED` |
| `status` | project availability/completed state | `CORE_SHARED` |
| `second_round_requested`, `second_round_requested_at` | Module 7 project-level collection-stage opening flag | `CORE_SHARED_WITH_MODULE7_OWNER` |
| `teacher_id` | project supervisor relationship | `CORE_SHARED` |
| `created_at`, `updated_at`, `version` | audit/optimistic-lock metadata | `CORE_SHARED` |

Consider moving these fields out of `PROJECT` into `PROJECT_SHOWCASE_PROFILE`:

| Current field | Current active behavior | Proposed owner |
| --- | --- | --- |
| `poster_url` | Showcase cover fallback, project-detail published-outcome fallback, Workspace publication compatibility target | Module 8 Showcase profile, with Workspace still owning source outcome in `PROJECT_CLOSURE` |
| `academic_year` | Showcase year filter and timeline | Module 8 Showcase profile |
| `likes_count` | cached sort/display count for Showcase likes | Module 8 Showcase profile, backed by `PROJECT_LIKE` |

Audit separately, do not casually remove in Pass 2:

| Current field | Evidence | Pass 2 stance |
| --- | --- | --- |
| `is_excellent` | `DataLoader` writes it from seed data, but `ShowcaseService` currently computes `isExcellent` as top 5 percent by likes per year and does not read the stored field | Candidate legacy seed/display field. Remove only after a focused test proves visible outstanding behavior stays computed and seed/demo expectations do not need manual curation. |
| `delegated_reviewer_account_id` | No active setter found in the quick audit, but active reads remain in Module 2 dashboard queries, Module 5 teacher decision authorization, and Module 9 admin response mapping | Separate legacy-field audit. Because active reads exist, it is not a safe Pass 2 deletion by default. |

## 4. Target Table Meaning

After the approved implementation, the database should be easier to explain:

| Table | Module/business owner | Meaning |
| --- | --- | --- |
| `PROJECT` | shared core, with Module 6 publishing and Module 7 second-round writes | What the project is, who owns it, whether it can be applied to, and its active lifecycle state |
| `PROJECT_SHOWCASE_PROFILE` | Module 8 Past Showcase | How a project is displayed in the Past Showcase after completion or publication |
| `PROJECT_LIKE` | Module 8 Past Showcase | Which student/teacher account liked which Showcase project |
| `FAVORITE_PROJECT` | Module 3 BrowseProjects/Favorites | Which student account bookmarked which active/browseable project |
| `PROJECT_CLOSURE` | Module 8 Workspace closure | The source outcome poster/summary and closure/evaluation state |

Important distinction:

- `PROJECT_SHOWCASE_PROFILE` is display/profile metadata for Showcase.
- `PROJECT_CLOSURE` remains the Workspace outcome source of truth.
- `PROJECT_LIKE` remains per-account interaction history.
- `FAVORITE_PROJECT` remains student project-hall bookmark data.

## 5. Proposed `PROJECT_SHOWCASE_PROFILE` Shape

If the implementation pass is approved, add:

```java
package com.cpt202.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "project_showcase_profile")
public class ProjectShowcaseProfile {

    @Id
    @Column(name = "project_code", length = 14)
    private String projectCode;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "project_code")
    private Project project;

    @Column(name = "poster_url", length = 500)
    private String posterUrl;

    @Column(name = "academic_year")
    private Integer academicYear;

    @Builder.Default
    @Column(name = "likes_count", nullable = false)
    private Integer likesCount = 0;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void ensureDefaults() {
        if (likesCount == null) {
            likesCount = 0;
        }
    }
}
```

Repository:

```java
package com.cpt202.backend.repository;

import com.cpt202.backend.entity.ProjectShowcaseProfile;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectShowcaseProfileRepository extends JpaRepository<ProjectShowcaseProfile, String> {

    List<ProjectShowcaseProfile> findByProjectProjectCodeIn(Collection<String> projectCodes);
}
```

## 6. Implementation Tasks

### Task 1: Lock Current Behavior With Characterization Tests

**Files:**

- Add or extend: `backend/src/test/java/com/cpt202/backend/integration/flow/WorkspaceOutcomeIntegrationTest.java`
- Add or extend: `backend/src/test/java/com/cpt202/backend/integration/browseprojects/BrowseProjectsSmokeIntegrationTest.java`

- [ ] **Step 1: Confirm BrowseProjects favorites remain active Module 3 behavior**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=BrowseProjectsSmokeIntegrationTest" test
```

Expected before and after Pass 2 implementation: PASS. This proves `FAVORITE_PROJECT` is not a deletion candidate.

- [ ] **Step 2: Confirm Showcase likes and Workspace publication remain active Module 8 behavior**

Run:

```powershell
cd backend
.\mvnw.cmd "-Dtest=WorkspaceOutcomeIntegrationTest" test
```

Expected before and after Pass 2 implementation: PASS. This proves `PROJECT_LIKE`, Showcase visibility, project-detail outcome display, and Workspace publication behavior must be preserved.

### Task 2: Add Module 8 Showcase Profile Storage

**Files:**

- Create: `backend/src/main/java/com/cpt202/backend/entity/ProjectShowcaseProfile.java`
- Create: `backend/src/main/java/com/cpt202/backend/repository/ProjectShowcaseProfileRepository.java`
- Modify: `backend/src/main/java/com/cpt202/backend/DataLoader.java`
- Modify: `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`

- [ ] **Step 1: Add the new entity and repository**

Use the code in section 5.

- [ ] **Step 2: Seed Showcase profiles from `init-data.json` without changing visible seed data**

In `DataLoader`, keep project creation for core fields, then create a `ProjectShowcaseProfile` when the seed project has `posterUrl`, `academicYear`, or `likesCount`.

Implementation shape:

```java
Project savedProject = projectRepository.save(project);
if (projectDTO.getPosterUrl() != null || projectDTO.getAcademicYear() != null || projectDTO.getLikesCount() != null) {
    projectShowcaseProfileRepository.save(ProjectShowcaseProfile.builder()
        .project(savedProject)
        .posterUrl(decodeUnicodeEscapes(projectDTO.getPosterUrl()))
        .academicYear(projectDTO.getAcademicYear())
        .likesCount(projectDTO.getLikesCount() == null ? 0 : projectDTO.getLikesCount())
        .build());
}
```

Also add `PROJECT_SHOWCASE_PROFILE` to `RESET_TABLES` before `PROJECT` is reseeded.

- [ ] **Step 3: Backfill local H2 data before dropping old `PROJECT` columns**

In `LegacySchemaPatch`, add a method that inserts missing profile rows from old `PROJECT` columns when those columns still exist:

```java
private void backfillProjectShowcaseProfile() {
    if (!tableExists("PROJECT_SHOWCASE_PROFILE") || !columnExists("PROJECT", "POSTER_URL")) {
        return;
    }
    applySilently("""
        insert into project_showcase_profile (project_code, poster_url, academic_year, likes_count, updated_at)
        select p.project_code, p.poster_url, p.academic_year, coalesce(p.likes_count, 0), current_timestamp
        from project p
        where (p.poster_url is not null or p.academic_year is not null or p.likes_count is not null)
          and not exists (
              select 1 from project_showcase_profile s where s.project_code = p.project_code
          )
        """, "Backfilled PROJECT_SHOWCASE_PROFILE from legacy PROJECT showcase columns");
}
```

Only call this after the table exists. Add helper methods `tableExists(...)` and `columnExists(...)` using `information_schema`.

### Task 3: Move Showcase Reads/Writes To The Profile

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java`
- Modify: `backend/src/main/java/com/cpt202/backend/module8/service/WorkspaceService.java`

- [ ] **Step 1: Update `ShowcaseService` to read profile metadata**

Replace direct reads of:

```java
project.getAcademicYear()
project.getLikesCount()
project.getPosterUrl()
```

with profile-aware reads:

```java
Integer year = profile == null ? null : profile.getAcademicYear();
Integer likes = profile == null ? 0 : profile.getLikesCount();
String posterUrl = closurePosterIfPublished(project, closure, profile);
```

Keep `PROJECT_LIKE` as the per-account liked-state table. On like/unlike, update `ProjectShowcaseProfile.likesCount` from `projectLikeRepository.countByProjectProjectCode(projectCode)`.

- [ ] **Step 2: Update Workspace publication compatibility**

When the teacher publishes the Workspace poster, update or create the project's `ProjectShowcaseProfile.posterUrl` instead of copying the URL into `Project.posterUrl`.

When the teacher keeps the outcome private, clear `ProjectShowcaseProfile.posterUrl` only if it came from the Workspace publication path. Preserve any seed/demo profile poster for already-completed showcase projects unless the current product rule says private closure should hide it.

- [ ] **Step 3: Update project detail outcome fallback**

Project detail should still return the same visible JSON fields:

```text
posterUrl
outcomePosterUrl
outcomeSummary
outcomePublished
```

But the fallback should read from `PROJECT_SHOWCASE_PROFILE.poster_url` rather than `PROJECT.poster_url`.

### Task 4: Retire Only Proven Legacy PROJECT Columns

**Files:**

- Modify: `backend/src/main/java/com/cpt202/backend/entity/Project.java`
- Modify: `backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java`
- Modify: `backend/src/main/java/com/cpt202/backend/DataLoader.java`
- Modify: `ai_memory/database_structure_current.md`

- [ ] **Step 1: Remove `posterUrl`, `academicYear`, and `likesCount` from `Project` only after Task 3 compiles and tests pass**

Remove fields and builder usage:

```java
private String posterUrl;
private Integer academicYear;
private Integer likesCount;
```

Then add legacy H2 patches:

```java
dropColumnIfExists("PROJECT", "POSTER_URL", "alter table project drop column poster_url");
dropColumnIfExists("PROJECT", "ACADEMIC_YEAR", "alter table project drop column academic_year");
dropColumnIfExists("PROJECT", "LIKES_COUNT", "alter table project drop column likes_count");
```

- [ ] **Step 2: Treat `isExcellent` as a field-level audit, not automatic deletion**

If the implementation pass proves `PROJECT.is_excellent` has no active product read and the current UI should keep computed Top 5 percent behavior, remove it with:

```java
dropColumnIfExists("PROJECT", "IS_EXCELLENT", "alter table project drop column is_excellent");
```

If the user wants manually curated excellent projects later, do not remove the concept. Add an explicit `excellent_override` or `curated_excellent` field to `PROJECT_SHOWCASE_PROFILE` and update `ShowcaseService` deliberately.

- [ ] **Step 3: Do not touch `delegated_reviewer_account_id` in this pass**

Create a separate evidence note if needed. Because active reads still exist, removing it in Pass 2 would combine a Showcase-profile refactor with delegated-review feature retirement.

### Task 5: Verification

Run these commands after implementation:

```powershell
cd backend
.\mvnw.cmd "-Dtest=WorkspaceOutcomeIntegrationTest,BrowseProjectsSmokeIntegrationTest" test
```

Expected: PASS.

```powershell
cd backend
.\mvnw.cmd -DskipTests compile
```

Expected: PASS.

```powershell
cd frontend/cpt202-frontend
npm.cmd run build
```

Expected: PASS. Existing Vite large chunk warning is acceptable if unchanged.

Run a touched-file diff check rather than broad `git diff --check` if the pre-existing `workflow/DatabaseRedesign/database_audit_matrix.md` whitespace issue remains:

```powershell
git diff --check -- backend/src/main/java/com/cpt202/backend/entity/Project.java backend/src/main/java/com/cpt202/backend/entity/ProjectShowcaseProfile.java backend/src/main/java/com/cpt202/backend/repository/ProjectShowcaseProfileRepository.java backend/src/main/java/com/cpt202/backend/module8/service/ShowcaseService.java backend/src/main/java/com/cpt202/backend/module8/service/ProjectDetailService.java backend/src/main/java/com/cpt202/backend/module8/service/WorkspaceService.java backend/src/main/java/com/cpt202/backend/DataLoader.java backend/src/main/java/com/cpt202/backend/LegacySchemaPatch.java ai_memory/database_structure_current.md ai_memory/short_term.md
```

Expected: no new whitespace errors in touched files.

### Task 6: Documentation Updates After Implementation

**Files:**

- Modify: `ai_memory/database_structure_current.md`
- Modify: `ai_memory/short_term.md`

- [ ] **Step 1: Update the current database map**

Record that the active table set increased by one if `PROJECT_SHOWCASE_PROFILE` is added. This is acceptable because Pass 2 optimizes clarity, not table count.

Explain:

```text
PROJECT is the shared project body.
PROJECT_SHOWCASE_PROFILE is the Module 8 Past Showcase display extension.
PROJECT_LIKE remains Module 8 per-account like data.
FAVORITE_PROJECT remains Module 3 BrowseProjects/Favorites data.
PROJECT_CLOSURE remains Workspace outcome source data.
```

- [ ] **Step 2: Update short-term memory**

Record:

- files changed;
- which active features were preserved;
- verification run;
- whether `is_excellent` was kept, moved, or removed;
- whether old `PROJECT` showcase columns were dropped from local H2 via `LegacySchemaPatch`;
- remaining deferred legacy candidates, especially `delegated_reviewer_account_id`.

## 7. Non-Scope For Pass 2

Do not combine this pass with:

- deleting `FAVORITE_PROJECT`;
- deleting `PROJECT_LIKE`;
- deleting Past Showcase;
- deleting Workspace outcome publication;
- moving `PROJECT_CLOSURE` poster/summary into a Showcase-only table;
- changing public frontend routes or public API paths;
- changing `ApplicationStatus` or second-round state semantics;
- removing `delegated_reviewer_account_id` without a separate delegated-review audit;
- deleting local `backend/data/appdb.*`, `backend/uploads/**`, `.obsidian/`, or reference folders.

## 8. Ready-To-Paste Prompt For Implementation

```text
Please implement only workflow/DatabaseRedesign/pass2_project_boundary_clarity_plan.md.

The goal is database structure clarity, not feature deletion. Preserve current frontend-visible features. Keep FAVORITE_PROJECT as Module 3 BrowseProjects/Favorites data. Keep PROJECT_LIKE as Module 8 Past Showcase like data. Add PROJECT_SHOWCASE_PROFILE only for Module 8 Past Showcase display metadata if implementing the split.

Do not delete favorites, likes, Past Showcase, Workspace outcome publication, ProjectClosure, ProjectMember, Evaluation, application state fields, uploads, or local H2 runtime files. Do not touch workflow/DatabaseRedesign/database_audit_matrix.md unless explicitly approved.

Run WorkspaceOutcomeIntegrationTest and BrowseProjectsSmokeIntegrationTest, then backend compile, frontend build, and touched-file diff checks. Update ai_memory/database_structure_current.md and ai_memory/short_term.md with actual results.
```
