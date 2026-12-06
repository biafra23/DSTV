---
name: security-fix
description: "Fixing a vulnerability that is not public yet (privately reported or discovered in shipped code). Replaces Workflow steps 3 to 5: no PR and no push to any branch before the owner merges via a private advisory fork, run all CI checks locally, hand off a patch and report in neutral wording until the advisory is published. Use before working on or immediately upon discovering an unpublicized vulnerability."
---

# Fixing a privately reported vulnerability

If you come across an unpublicized vulnerability in code already on `main`
(for example, auth token leakage, insecure storage, or an exported component
flaw), stop and inform the owner (`biafra23`) privately in the conversation
before mentioning it in any commit, PR, issue, or review reply.

This skill replaces steps 3 to 5 of the Workflow (and uses an unpushed local
branch for step 1). All other rules in `CLAUDE.md` still apply.

## Two periods: before merge, and until advisory publication

**Before the owner merges the fix, nothing leaves the machine** except the
patch and report handed directly to the owner:

- **No push to any branch** of `biafra23/DSTV` (public branches disclose the
  fix regardless of commit message).
- No public PR, issue, discussion, or comment on GitHub or any external
  service.

**From merge until the advisory is published, wording stays neutral:**

- Branch names, commit messages, code comments, PRs, and changelog entries
  describe *what* changed ("sanitize Authorization header in logger"), never
  that it was a security vulnerability, how to exploit it, or who reported
  it.

## Steps

1. **Verify local build works first:** run `./gradlew :api:testAndroidHostTest`
   to confirm Gradle and repositories are reachable before coding.
2. **Code the fix on a local branch off `main`** — never push it. Write
   neutral commit messages (no line numbers). Keep a reproduction test in a
   separate commit so the owner can choose whether to land it with the fix or
   after advisory publication.
3. **Run CI checks locally** (GitHub does not run CI on private advisory
   forks):
   - `./gradlew build` (all module tests, Android lint, debug + release APKs)
   - `python3 -I scripts/test_pr_scope.py`
   - Verify no `androidx.compose.ui.tooling` or unexpected exported components
     appear in the debug/release APK manifests (`aapt2 dump xmltree`).
   - Report any check that was skipped as "not run", never "passed".
4. **Self-review** the diff locally (`/code-review` or `/reviewer`, never
   posting to GitHub) and fix findings.
5. **Hand off to the owner:** write patches to a git-ignored directory so a
   stray `git add` cannot stage them:

   ```bash
   git format-patch -o build/security-fix origin/main
   ```

   Provide a concise report alongside the patch: base commit SHA, summary of
   the fix, every local check result (passed / failed / not run + reason),
   and what follow-up the release will need.
6. **The owner merges** the fix through the private GitHub Security Advisory
   fork. Never merge yourself.
7. **After merge, before release:** verify `ci.yml` and `android-apk.yml` are
   green on `main`. Fix any breakage via a normal neutrally worded PR before
   cutting a release.
8. **Release & publish:** prepare the release PR neutrally (`.claude/skills/release/SKILL.md`).
   After the owner publishes the release and advisory, add the `GHSA-…`
   reference to `CHANGELOG.md` in a follow-up PR.
