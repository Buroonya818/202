# Student Dashboard Redesign Draft

Last updated: 2026-04-29

This is a planning draft only. No implementation is currently active.

## User Design Direction

The student dashboard should become a focused action page instead of a mixed landing page.

Confirmed direction:

- Remove recommended projects from the dashboard.
- Keep project discovery and recommendations in `Browse Projects`.
- Dashboard should focus on the student's own application flow.
- Use three main dashboard functions:
  - compact `My Applications`
  - recent notifications
  - my schedule / arrangements

## Proposed Layout

Recommended page structure:

```text
[Optional light status strip]

[My Applications - compact horizontal section]

[Recent Notifications] [My Schedule]
```

## My Applications

Purpose:

- Provide a compact view of the student's current applications.
- Show only key status and next actions.
- Avoid duplicating the full tracker page.

Suggested behavior:

- Display applications horizontally as compact cards or a dense horizontal list.
- Limit visible items to the most important 3-5 applications.
- Sort by urgency:
  - pending offer response
  - pending interview response
  - confirmed upcoming interview
  - submitted / waiting review
  - closed applications
- Each item should show:
  - project title
  - supervisor name
  - status badge
  - one-line next step
  - quick action button

Possible quick actions:

- `View`
- `Respond`
- `Review Offer`
- `Withdraw`
- `Workspace`

## Recent Notifications

Purpose:

- Tell the student what recently changed.
- Keep this as a passive information area, not a form-heavy panel.

Suggested content:

- interview invitation received
- offer issued
- offer accepted / rejected
- application rejected / withdrawn
- second-round notices
- emergency/system notices if relevant

Suggested display:

- timeline or list style
- small type-colored dot
- title
- short message
- timestamp
- optional details link

## My Schedule

Purpose:

- Show upcoming student-specific arrangements.
- Replace generic project recommendations with time-sensitive personal items.

Suggested content:

- confirmed interview time
- interview slot selection needed
- offer response deadline
- second-round deadline or reminder
- accepted-offer workspace entry if applicable

Suggested display:

- date/time block
- item type: Interview / Offer / Action Required
- project title
- action link to `/student/offer`, `/student/tracker`, or `/student/workspace`

## Optional Status Strip

The user liked the first idea, but implementation should remain lightweight.

Possible status items:

- current phase: Normal Round / Second Round / Offer Accepted
- application slots used
- action-required count
- profile completion

This strip should not become a fourth large module. It should only help orient the student.

## Current Decision

The exploratory implementation was reverted. Keep this draft as the design reference and implement later after layout constraints, language choice, and exact interaction rules are confirmed.
