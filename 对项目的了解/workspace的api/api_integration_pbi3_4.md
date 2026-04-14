# Frontend & Backend Integration Specification (PBI 3 & 4)

This document outlines the API endpoints, payload structures, and expected database behaviors required to fully integrate the Student & Teacher Workspace functionalities (PBI 3: Mutual Project Termination, PBI 4: Mutual Evaluation Form).

## Overview of Database Mapping
- Both functionalities revolve around the `ProjectMember` entity (the junction table between `User` and `Project`).
- **PBI 3 (Termination)** modifies the `status` enum field within `ProjectMember`.
- **PBI 4 (Evaluation)** requires inserting records into a new `Evaluation` table, linked to both the `Project` and the target `User` (student).

---

## 📌 PBI 3: Project Termination Workflow

### 1. Student Requests Termination
**Endpoint**: `POST /api/student/projects/{projectId}/termination`
**Payload**:
```json
{
  "terminationReason": "Time conflict with other courses."
}
```
**Backend Actions**:
1. Locate the `ProjectMember` record where `student_id` = {currentUser} and `project_id` = {projectId}.
2. Update `status` from `ACTIVE` to `PENDING_TERMINATION`.
3. Save `terminationReason` to the record (or a dedicated workflow log table).
4. (Optional) Trigger an system notification to the assigned Teacher.

### 2. Teacher Approves Termination
**Endpoint**: `POST /api/teacher/projects/members/{memberId}/approve-termination`
**Expected Response**: `200 OK`
**Backend Actions**:
1. Check if `ProjectMember` is indeed `PENDING_TERMINATION`.
2. Delete the record entirely, OR update `status` to `TERMINATED`.
3. **CRITICAL**: Decrement the project's current active member count to free up 1 capacity slot for potential Second-Round applications.

### 3. Teacher Rejects Termination
**Endpoint**: `POST /api/teacher/projects/members/{memberId}/reject-termination`
**Payload**:
```json
{
  "feedback": "Project is almost complete, please continue your work."
}
```
**Backend Actions**:
1. Update the `ProjectMember` `status` back to `ACTIVE`.
2. Persist the `feedback` message so the `StudentWorkspaceView` can render it as a rejection warning banner.

---

## 📌 PBI 4: Post-Project Evaluation Workflow

### 1. Student Submits Evaluation & Survey
**Endpoint**: `POST /api/student/projects/{projectId}/evaluation`
**Payload**:
```json
{
  "rating": 5,
  "review": "Excellent supervision and great learning experience.",
  "surveyData": {
    "sys_usability": "Very Good",
    "suggestions": "No suggestions."
  }
}
```
**Backend Actions**:
1. Create an `Evaluation` entity linking the student as the *evaluator* and the project/teacher as the *evaluatee*.
2. Mark the student's evaluation lock flag as `true` (if tracking bi-directional locks on the `ProjectMember` record).

### 2. Teacher Submits Evaluation & Survey
**Endpoint**: `POST /api/teacher/projects/members/{memberId}/evaluation`
**Payload**:
```json
{
  "teacherAdvice": "The student demonstrated excellent coding standard.",
  "surveyData": {
    "sys_efficiency": "Good",
    "suggestions": "Make the UI load faster."
  }
}
```
**Backend Actions**:
1. Update the same `Evaluation` entity (or create a paired entry) so the student can fetch and read the `teacherAdvice`.
2. If using unified `Evaluation` records, ensure proper RLS (Row Level Security) so students only see records belonging to their own ID.

---

## Data Fetching Requirements 

For rendering the two main tabs (Active vs. Archived):
*   **Active Tab (`GET /api/*/workspace/active`)**: Should return a list of projects/members where status is `ACTIVE` or `PENDING_TERMINATION` and the project is conceptually "ongoing" (e.g., date-based check).
*   **Archived Tab (`GET /api/*/workspace/archived`)**: Should return projects/members where the project is fundamentally `CLOSED`. It must also return the boolean `isEvaluated` and `teacherAdvice` if already submitted by the supervisor.
