# Agent Workflow

Last updated: 2026-04-26

This file defines the default workflow for agents in this repository.

Read this after `AGENT_QUICKSTART.md`.

## 1. Purpose

The repository is currently operated in sequential mode:

- one active agent at a time
- the next agent resumes from repository documents, not from chat memory

This document exists to prevent:

- handoff loss between sessions
- repeated repo rediscovery
- accidental edits without understanding current task state
- silent overwrites of unfinished work

## 2. Default Startup Order

Every new agent should start with:

1. `AGENT_QUICKSTART.md`
2. `CURRENT_TASK.md`
3. `git status`
4. only then start analysis or implementation

## 3. Core Rules

### Rule 1: Only one implementing agent at a time

Do not assume parallel ownership.

If the repository already contains unfinished task notes or dirty files, treat them as the active workstream unless clearly marked otherwise.

### Rule 2: `CURRENT_TASK.md` is the live handoff

This file should always answer:

- what is being worked on
- what was already done
- what files matter
- what remains
- what the next agent should do first

### Rule 3: Update the task file before stopping

Before ending a work session, the agent should update `CURRENT_TASK.md` with:

- progress made
- files changed
- blockers
- next recommended step

### Rule 4: Never revert unrelated dirty changes

If `git status` shows unexpected modifications:

- inspect them
- assume they may be from the user or a prior agent
- do not wipe or reset them unless explicitly asked

### Rule 5: Use feature handoff files only when the task becomes large

Most of the time:

- `CURRENT_TASK.md` is enough

If a task becomes large or multi-phase:

- optionally create or reuse a file under `agent_handoffs/`
- summarize the latest state back into `CURRENT_TASK.md`

## 4. Recommended Sequential Workflow

1. Read `AGENT_QUICKSTART.md`
2. Read `CURRENT_TASK.md`
3. Check `git status`
4. Inspect relevant files
5. Implement the next logical step
6. Verify the result
7. Update `CURRENT_TASK.md`

## 5. Suggested `CURRENT_TASK.md` Content

The file should contain:

- task name
- status
- objective
- current owner or last agent
- key files
- current findings
- files changed
- blockers
- next step

## 6. Optional Files

The repo may still contain:

- `AGENT_STATUS_BOARD.md`
- `agent_handoffs/*.md`

In sequential mode:

- these are optional
- they are not required for every task
- `CURRENT_TASK.md` is the primary live state file

## 7. Bottom Line

For this repository, the default assumption is:

- one agent at a time
- one live task file
- one persistent architecture summary
- all continuity restored from repo docs plus `git status`
