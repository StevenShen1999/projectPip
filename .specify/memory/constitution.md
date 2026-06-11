<!--
Sync Impact Report
==================
Version change: (template, unversioned) → 1.0.0
Rationale: Initial ratification — all template placeholders filled.

Modified principles: n/a (initial adoption)
Added sections:
  - Core Principles (5): I. Spec-First Development; II. Independently Testable
    User Stories; III. Test-First When Tests Are In Scope; IV. Simplicity &
    Justified Complexity; V. Explicitness Over Assumption
  - Additional Constraints
  - Development Workflow
  - Governance
Removed sections: none

Templates reviewed for consistency:
  - .specify/templates/plan-template.md ✅ aligned (Constitution Check gate +
    Complexity Tracking table match Principles IV and V)
  - .specify/templates/spec-template.md ✅ aligned (prioritized, independently
    testable user stories match Principle II; NEEDS CLARIFICATION markers match
    Principle V)
  - .specify/templates/tasks-template.md ✅ aligned (tests optional unless
    requested, written first when in scope — matches Principle III; story-grouped
    phases match Principle II)
  - .specify/templates/checklist-template.md ✅ no constitution references
  - .specify/templates/commands/ — directory not present; command skills live in
    .claude/skills/ and contain no agent-specific or outdated references ✅

Follow-up TODOs:
  - Revisit Additional Constraints once the project's technology stack is chosen
    (repo currently contains no source code; constraints are intentionally
    technology-agnostic).
-->

# Pip Constitution

## Core Principles

### I. Spec-First Development

Every feature MUST begin as a specification under `specs/[###-feature-name]/spec.md`
before any planning or implementation occurs. The artifact chain is strictly ordered:
specification → implementation plan → task list → code. No code is written for a
feature that lacks an approved spec and plan. Specifications describe user value and
behavior in technology-agnostic terms; implementation details belong in the plan.

**Rationale**: This repository is built around spec-driven development; the spec is
the single source of truth that every downstream artifact must trace back to.

### II. Independently Testable User Stories

Every user story in a specification MUST be prioritized (P1, P2, P3, …) and MUST be
independently implementable, testable, and deliverable. Implementing only the P1
story MUST yield a viable MVP. Tasks MUST be grouped by user story so that any story
can be completed, validated, and demoed without depending on lower-priority stories.

**Rationale**: Independent slices enable incremental delivery, parallel work, and an
unambiguous definition of "done" for each increment.

### III. Test-First When Tests Are In Scope

Tests are included for a feature only when the specification explicitly requests
them. When tests are in scope, they MUST be written before implementation and MUST
be observed to fail before the implementation that makes them pass is written
(red-green-refactor). Contract and integration tests take priority over unit tests
for cross-component behavior.

**Rationale**: Making test scope an explicit spec decision keeps small features
lightweight, while the test-first rule guarantees that tests, when present, actually
verify behavior rather than confirm it after the fact.

### IV. Simplicity & Justified Complexity

Start with the simplest structure that satisfies the specification (single project,
direct implementations, no speculative abstraction). Any added complexity — extra
projects, architectural patterns, new dependencies — MUST be recorded in the plan's
Complexity Tracking table with the concrete need it serves and why the simpler
alternative was rejected. Unjustified complexity fails the Constitution Check gate.

**Rationale**: YAGNI enforced as a review gate, not an aspiration, keeps the
codebase navigable as features accumulate.

### V. Explicitness Over Assumption

Ambiguity MUST be surfaced, not silently resolved. Specifications and plans MUST
mark unresolved questions with `[NEEDS CLARIFICATION: …]` markers, and those markers
MUST be resolved (via `/speckit-clarify` or explicit Assumptions entries) before
implementation begins. Reasonable defaults are permitted only when recorded in the
spec's Assumptions section.

**Rationale**: Hidden assumptions are the dominant source of rework in spec-driven
flows; forcing them into the artifacts makes them reviewable and cheap to correct.

## Additional Constraints

- The technology stack is declared per feature in the plan's Technical Context
  section; until the project adopts a baseline stack, plans MUST NOT assume one.
- All artifacts (specs, plans, tasks, this constitution) are Markdown files checked
  into the repository and versioned with the code they govern.
- Dates in all artifacts use ISO format (YYYY-MM-DD).

## Development Workflow

- Features follow the Spec Kit lifecycle: `/speckit-specify` → `/speckit-clarify`
  (when ambiguity exists) → `/speckit-plan` → `/speckit-tasks` →
  `/speckit-implement`, with `/speckit-analyze` available for cross-artifact
  consistency checks.
- Each feature is developed on its own feature branch (`###-feature-name`), created
  by the git extension hooks; work is committed at each lifecycle step via the
  configured auto-commit hooks.
- The plan's Constitution Check gate MUST pass before Phase 0 research begins and
  MUST be re-checked after Phase 1 design. Violations require a Complexity Tracking
  entry or a revised design.
- Implementation proceeds in priority order (P1 first), stopping at each story
  checkpoint to validate independently before continuing.

## Governance

This constitution supersedes all other development practices in this repository.
Amendments are made by editing this file via the `/speckit-constitution` command:
the change MUST include a version bump, an updated Sync Impact Report, and
propagation of any affected rules into the dependent templates under
`.specify/templates/`.

Versioning follows semantic versioning: MAJOR for backward-incompatible principle
removals or redefinitions, MINOR for new or materially expanded principles or
sections, PATCH for clarifications and wording fixes.

Compliance is reviewed at the plan stage (Constitution Check gate) and during
`/speckit-analyze`. Any artifact found violating a principle MUST be corrected or
the violation explicitly justified before implementation continues.

**Version**: 1.0.0 | **Ratified**: 2026-06-10 | **Last Amended**: 2026-06-10
