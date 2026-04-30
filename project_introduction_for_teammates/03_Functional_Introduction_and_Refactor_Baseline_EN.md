# CPT202 Platform Functional Introduction and Refactor Baseline

## 1. Product Purpose

The CPT202 platform is an academic project matching and collaboration system for students, teachers, and administrators.

Its purpose is not only to display project information. The platform should support the full workflow from project discovery, application submission, teacher review, interview scheduling, offer confirmation, project workspace management, exit handling, project closure, and final showcase.

Because the current repository may be refactored or significantly adjusted in the future, this document focuses on expected product behavior rather than current implementation details. Page structure, code organization, and backend design may change, but the core functional expectations should remain stable.

## 2. User Roles

### Student

Students should be able to:

- Register and log in.
- Complete their profile before using core project features.
- Browse projects published by regular teachers before applying.
- Open the Project Detail page to understand project content, supervisor information, required skills, capacity, and project status.
- Save projects to Favorites for later comparison.
- Submit project applications.
- Track application status in the Application Tracker.
- Respond to interview invitations.
- Accept or reject offers.
- Enter the Workspace after accepting an offer.
- Submit an Exit Request when a special situation requires leaving an accepted project.
- Browse past excellent projects in the Showcase for inspiration on topics, posters, and final deliverables.

### Teacher

Teachers should be able to:

- Register and log in.
- Complete and maintain their profile.
- Publish project opportunities.
- View students who applied to their projects.
- Review student applications.
- Send interview invitations.
- Arrange or provide interview time slots for each candidate.
- Send offers to selected students.
- Manage accepted students and project teams in the Workspace.
- Review and decide student Exit Requests.
- Manage project artifacts and final materials.
- Complete project closure, evaluation, and showcase-related tasks.

### Administrator

Administrators should be able to:

- Monitor the overall platform state.
- Manage user accounts.
- Configure system-level policies.
- Initialize or manage Second Round Selection.
- Control Blind Recruiting settings.
- Manage recommendation policy.
- Review special project requests.
- Moderate Q&A or reported content.
- Publish emergency notices.
- View Operation Logs for auditing.

## 3. Main Functional Modules

### Authentication and Profile Completion

The platform should support login and registration for students, teachers, and administrators.

Students and teachers should complete required profile information before using their core role-specific features. This ensures that applications, reviews, interviews, and offers are based on meaningful user information.

### Project Hall and Project Detail

Before submitting applications, students should be able to browse projects published by regular teachers in the Project Hall.

Each project should provide enough information for students to make an informed decision, including:

- Project title.
- Supervisor.
- Project description.
- Required skills or background.
- Capacity.
- Current application status.
- Related poster or project material.

The goal of this module is to help students compare directions, difficulty, and interest fit before applying.

### Application Flow

Students should be able to submit applications to projects and track their progress.

The application status should clearly show the current stage, such as:

- Submitted.
- Under Review.
- Interview Pending.
- Interview Confirmed.
- Offer Sent.
- Accepted.
- Rejected.
- Withdrawn.

This flow is one of the core business processes of the platform and should be preserved during future refactoring.

### Teacher Review and Interview Scheduling

Teachers should be able to review applicants for their own projects based on student profiles and application content.

During the application process, each teacher should be able to arrange interview time slots for candidates or send selectable interview options. After the student responds, the application should move to the next stage.

The platform should connect application review, interview scheduling, and offer decisions into one coherent workflow.

### Offer Management

Teachers should be able to send offers to suitable students.

Students should be able to accept or reject offers. Once a student accepts an offer, the system should treat them as an official project member and move them into the Workspace stage.

### Workspace and Exit Request

After a student accepts an offer, the platform should provide a Workspace for project execution and closure management.

The Workspace should support:

- Viewing project members.
- Viewing project status.
- Uploading project artifacts or related materials.
- Receiving teacher feedback.
- Project closure confirmation.
- Project evaluation.
- Showcase-related actions.
- Student Exit Requests for special cases.

The post-acceptance exit mechanism is important. An accepted student should not be removed casually. If a student needs to leave a project, the platform should provide a clear request, review, decision, and status update process.

### Second Round Selection

If some students remain unmatched after the first round, or some projects still have vacancies, the platform should support Second Round Selection.

Expected behavior includes:

- Administrators control whether Second Round Selection is globally open.
- Teachers decide whether their underfilled projects are open for second-round applications.
- Students participate only when allowed by the rules.
- Existing accepted students should not be removed casually.
- If an accepted student needs to leave, the Exit Request process should be used.

This module connects student, teacher, and administrator behavior, so its business rules should be protected during refactoring.

### Showcase

The platform should provide a Showcase area for completed or excellent projects.

This module is not only for displaying past achievements. It should also help future students get inspiration by reviewing previous project topics, poster styles, final deliverables, and project quality.

### Notifications and Operation Logs

The platform should notify users about important workflow events, such as:

- Application submitted.
- Interview invitation sent.
- Interview confirmed.
- Offer sent.
- Offer accepted or rejected.
- Exit Request submitted.
- Exit Request approved or rejected.
- Emergency notice published.

Administrators should be able to review Operation Logs to trace important actions across the system.

## 4. Refactor Principles

The project may be restructured, redesigned, or optimized in the future, but the main user-facing business behavior should remain stable.

Future refactoring should preserve:

- Project Hall and Project Detail before application.
- Application submission and Application Tracker.
- Teacher application review.
- Interview Scheduling for candidates.
- Interview invitation and student confirmation.
- Offer Management and student decision.
- Workspace after acceptance.
- Exit Request and approval mechanism after acceptance.
- Project member and artifact management.
- Administrator policy control.
- Second Round Selection rules.
- Showcase for past excellent projects and student inspiration.
- Important workflow notifications.
- Operation Logs.

Implementation details can change, but the expected product workflow should remain recognizable and reliable.

## 5. Summary

The core value of the CPT202 platform is managing a full academic project matching lifecycle.

It includes project publishing and discovery, student application, teacher review, interview scheduling, offer confirmation, project execution, exit handling, project closure, and final showcase.

These features should be treated as the functional baseline for future redesign or refactoring.
