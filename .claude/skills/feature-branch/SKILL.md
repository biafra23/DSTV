---
name: feature-branch
description: "How a multi-PR work item lands through a feature/<topic> branch so main stays releasable at every commit. Covers creating the feature branch, targeting part PRs to it, asking the owner once about merging parts, syncing main via merge, and landing the final PR into main. Use when a task spans more than one PR or grows beyond a single PR."
---

# Multi-PR plans land through a feature branch

**`main` must be releasable at every commit**: a `v*` tag cut from `main` at
any moment must not ship a half-finished feature. A work item planned as more
than one PR lands via `feature/<topic>`, never piece by piece on `main`.

## 1. Create the feature branch first

From the latest `main`, before coding part 1:

```bash
git fetch origin main && git push origin origin/main:refs/heads/feature/<topic>
```

## 2. Target every part PR to `feature/<topic>`

- Branch each part from the current head of `feature/<topic>`.
- Follow the full Workflow (code → review → PR → wait → address) on every
  part PR.
- Open each part's description with `Part k/n of feature/<topic>` and list
  the remaining parts so another session can pick up the plan from GitHub.

## 3. Ask the owner once whether you may merge parts yourself

Before coding part 1, ask the owner (`biafra23`) once for that plan whether
you may merge completed part PRs into `feature/<topic>` yourself. Never
carry permission over from an earlier plan.

- **If yes:** merge each part PR into `feature/<topic>` (merge commit, never
  auto-merge) only after CI is green, no merge conflicts exist, self-review
  and automated review have posted and been addressed on every thread, and no
  changes-requested review remains open. Note that a green `claude-review`
  check alone is not a posted review if `claude-review.yml` differs from
  `main`.
- **If no (or not answered yet):** report each completed part as "ready to
  merge into `feature/<topic>`" and wait for the owner.
- **In every case:** a PR into `main` (including the final PR) is NEVER yours
  to merge.

## 4. Keep `feature/<topic>` current with `main`

Merge `main` into `feature/<topic>` when needed — never rebase or force-push
while open part PRs are based on it:

- A clean merge (zero conflicts AND `./gradlew build` passes locally) may be
  pushed directly to `feature/<topic>`.
- A merge requiring conflict resolution or code edits goes through a PR into
  `feature/<topic>` so the resolution is reviewed.
- Any bug fix needed in code already on `main` lands on `main` via its own
  single PR, then reaches `feature/<topic>` through a merge.

## 5. Final PR: `feature/<topic>` → `main`

Open once all planned parts are merged into `feature/<topic>`:

- Run the full Workflow on the combined diff (`./gradlew build`, self-review,
  automated review against `main`'s instructions, full APK build via
  `pr-scope.yml`).
- Link every part PR in the description.
- Fix any review comments directly on `feature/<topic>` (never in a separate
  PR).
- Report "ready to merge" once green and all threads are answered; the owner
  merges into `main`.

## When this rule applies

- Single-PR fixes/features target `main` directly.
- If a single-PR task grows a second PR before merging, create
  `feature/<topic>` from `main` and retarget the open PR to it.
- Skipping the feature branch for a multi-PR plan is the owner's decision
  only.
