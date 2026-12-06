---
name: pr
description: "Open the pull request for the current branch and drive it to 'ready to merge'. Covers English-only GitHub writing, PR description structure (including TV testing/UI notes and session link last), monitoring PR activity, replying to every review comment on its own thread with a verdict, fixing on the PR branch, driving CI green, and never self-merging. Use at step 3 of the Workflow and whenever handling a review comment or CI failure on a PR."
---

# Open the PR and drive it

Steps 3 to 5 of the Workflow in `CLAUDE.md`, in full.

## Before opening

- Steps 1 and 2 are complete: the change is on its topic branch, self-reviewed
  (`/code-review` or `/reviewer`), and `./gradlew build` is green.
- The base branch is `main` for a single-PR work item, or `feature/<topic>`
  for a part of a multi-PR plan (`.claude/skills/feature-branch/SKILL.md`).
- If the PR changes any Android TV screen, focus flow, dialog, or player
  controls, verify D-pad navigation (and on a real TV / emulator when
  available) and note what changed in the PR description.

## Step 3: open the PR

**Write everything on GitHub in English**: PR title, description, commit
messages, review replies, and top-level comments. Commit messages must not
include line numbers.

The PR description holds, in this order:

1. **What changed and why.** For a feature, summarize along the layers
   touched (`:api`, `:shared` domain/data/viewmodel, `:tvApp` UI/DI).
2. **Multi-PR context (if applicable):** open with "Part k/n of
   `feature/<topic>`" and list the remaining parts.
3. **`## TV UI & Verification`:** note what changed visually or in D-pad /
   remote behavior (or "No UI change"), plus what was verified (unit tests,
   `./gradlew build`, and TV device/emulator verification if performed).
4. **The last line is the session link** — never the "🤖 Generated with
   Claude Code" footer:
   - Use the `link` field of `mcp__ccd_session_mgmt__get_session`
     (`session_id: "self"`). Wrap `claude://…` desktop links in backticks so
     they can be copied cleanly.
   - If running in a plain terminal, CI, or another agent without a session
     link, say so on that line.
   - Commit messages keep their `Co-Authored-By` trailer when appropriate.

Then rename the session if running in the Claude Code desktop app (see the
bottom of this file).

## Step 4: wait for review comments and CI

- **Claude Code desktop app:** immediately after `gh pr create` returns, call
  `mcp__ccd_pr__set_monitor` with the PR's URL, `auto_fix: true`, and
  `address_comments: true` (it is per-PR and off by default).
- **claude.ai/code cloud session:** immediately call `subscribe_pr_activity`
  with the owner, repo, and PR number without asking.
- **Any other host:** use whatever mechanism it offers to monitor the PR.
- Wait for CI and review feedback. "Pushed" is not "done".

## Step 5: address PR comments and CI

Drive CI to green and answer every review comment. Keep watching until the PR
is merged or closed.

**MERGING IS THE OWNER'S ACTION. NEVER MERGE A PR YOURSELF.** Not with
`gh pr merge`, not by enabling auto-merge, and not by adding the PR to a
merge queue. Green CI plus every comment answered means: report "ready to
merge" and keep watching. The only exception is a part PR into
`feature/<topic>` when the owner explicitly said yes for that plan.

### Replying to review comments

- **Respond to every review comment individually on its own thread.** Fixing
  silently in a follow-up commit is not a reply, and neither is posting only
  a single bulk summary.
- Top-level PR comments and review summary bodies have no inline thread;
  answer those in a single top-level `gh pr comment` quoting each point.
- **Verify every claim against the source before replying.** Reviewers
  (human, Copilot, `claude[bot]`) can occasionally be wrong; quote the file
  and symbol you checked.
- **State a plain verdict** in every reply:
  - *Accepted*: explain the fix and cite the commit hash.
  - *Disputed*: explain why with concrete evidence from the code. Do not
    break working code to appease an incorrect comment.
  - *Deferred*: note who decides and the options (always use *Deferred* for
    changes to standing project rules or architecture).
- Leave resolving threads to the reviewer or owner.
- Post threaded replies via `gh api`:

  ```bash
  gh api repos/biafra23/DSTV/pulls/<n>/comments --jq '.[].id'
  gh api repos/biafra23/DSTV/pulls/<n>/comments/<comment_id>/replies \
    --raw-field body="$(cat <<'EOF'
  Accepted — fixed in <sha>.
  EOF
  )"
  ```

### Fixing

- **Fix review comments on the PR's own branch**, never in a separate PR
  (except for pre-existing bugs already on `main`).
- **Drive CI to green.** Re-run `./gradlew build` locally before pushing
  fixes and confirm all GitHub Actions checks pass after pushing.

## Session title (Claude Code desktop app only)

Rename the session (`mcp__ccd_session_mgmt__set_session_title`,
`session_id: "self"`) automatically:
- `IS#<n>: <title>` once the issue number is known.
- `PR#<n>: <title>` right after `gh pr create` returns (replacing `IS#<n>`).
