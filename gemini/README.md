# ColorLinez — Agent Documentation & Project Rules

This directory holds the planning, UI mock, and workflow documentation used by
AI coding agents contributing to **ColorLinez** (`com.resomi.tinygamez.colorlinez`).

## Contents

- [implementation_plan.md](./implementation_plan.md) — Locked gameplay spec,
  architecture, component contracts, verification strategy, and 27-CL GitHub PR
  execution plan.
- [colorlinez_ui_mock.html](./colorlinez_ui_mock.html) — Approved interactive
  multi-form-factor Material 3 UI mock (Phone Portrait, Phone Landscape,
  Foldable Unfolded, Tablet, Desktop, Light/Dark themes, high-contrast 7-color
  sphere palette, and single-action Game Over / High Score celebration).

## Mandatory Behavioral Rules

1. **EGM Review Loop Before Every Handoff:** Run `/egm-review-loop` (resolving
   all P0 and P1 findings) on every plan, code change, and document before
   sending it to the maintainer for review.
2. **Atomic CL / GitHub PR Discipline:**
   - Every CL must have **one and only one intention** — scoped to a single
     algorithm, behavior, or UI component rather than bundling an entire
     architectural layer; split multi-feature changes into a chain of CLs.
   - Keep CLs human-reviewable in size: target ~100–400 LOC (including tests)
     for logic and UI CLs, and proactively break down any oversized CL (never
     shipping single CLs over 500 LOC of logic or 5,000 lines overall).
   - Every Git commit and PR must have a concise, precise title and a
     **single-paragraph description** not exceeding **100 words**.
   - Every line of every Git commit message (title and description) must not
     exceed **80 characters**.
   - All changes land via GitHub Pull Requests targeting protected `main` and
     must pass the required **`Build and Test`** GitHub Actions workflow
     ([.github/workflows/ci.yml](../.github/workflows/ci.yml)).
3. **Multi-Form-Factor Resizing:** The Android app must run and resize across
   phones (portrait and landscape), foldables (including hinge posture),
   tablets, and resizable desktop windows without clipping or losing game state.
