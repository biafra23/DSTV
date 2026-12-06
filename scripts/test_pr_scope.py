#!/usr/bin/env python3
"""Unit tests for .github/workflows/pr-scope.yml scoping rules.

Reads the embedded Python snippet directly from pr-scope.yml (between
`python3 - <<'PY'` and `PY`) and tests decide() and queue_pr() with no I/O.
Standard library only; run by ci.yml on every PR:

    python3 -I scripts/test_pr_scope.py
"""

import textwrap
import unittest
from pathlib import Path

WORKFLOW = Path(__file__).resolve().parent.parent / ".github" / "workflows" / "pr-scope.yml"


def load_script():
    lines = WORKFLOW.read_text(encoding="utf-8").splitlines()
    start = next(i for i, line in enumerate(lines) if line.strip() == "python3 - <<'PY'")
    end = next(i for i in range(start + 1, len(lines)) if lines[i].strip() == "PY")
    namespace = {"__name__": "pr_scope"}
    exec(compile(textwrap.dedent("\n".join(lines[start + 1 : end])), str(WORKFLOW), "exec"), namespace)
    return namespace


SCOPE = load_script()
NOTHING = {"code": False}
EVERYTHING = {"code": True}


def scope(*paths, labels=(), base="main", head="topic", expected=None, **cap):
    rows = [[path, ""] for path in paths]
    _, outputs, _ = SCOPE["decide"](set(labels), base, head, rows, len(rows) if expected is None else expected, **cap)
    return outputs


class Docs(unittest.TestCase):
    def test_docs_alone_skip_apk_build(self):
        for path in (
            "README.md",
            "CLAUDE.md",
            "CHANGELOG.md",
            "LICENSE",
            "docs/notes.md",
            ".claude/rules/ui.md",
            ".claude/skills/pr/SKILL.md",
            ".github/claude-review-prompt.md",
        ):
            with self.subTest(path=path):
                self.assertEqual(scope(path), NOTHING)

    def test_markdown_inside_src_counts_as_code(self):
        self.assertEqual(scope("tvApp/src/main/assets/help.md"), EVERYTHING)

    def test_unknown_path_fails_open_as_code(self):
        self.assertEqual(scope("something/new.txt"), EVERYTHING)


class Code(unittest.TestCase):
    def test_app_sources_and_build_files_count_as_code(self):
        for path in (
            "api/src/commonMain/kotlin/com/dreamingspanish/tv/api/DreamingSpanishEndpoints.kt",
            "shared/src/commonMain/kotlin/com/dreamingspanish/tv/viewmodel/HomeViewModel.kt",
            "tvApp/src/main/java/com/dreamingspanish/tv/AndroidTVPlayer.kt",
            "tvApp/src/main/AndroidManifest.xml",
            "tvApp/build.gradle.kts",
            "gradle/libs.versions.toml",
            "scripts/sign_release_apk.sh",
            ".github/workflows/android-apk.yml",
            ".github/workflows/pr-scope.yml",
        ):
            with self.subTest(path=path):
                self.assertEqual(scope(path), EVERYTHING)

    def test_rename_counts_previous_path(self):
        _, outputs, _ = SCOPE["decide"](
            set(), "main", "topic", [["docs/moved.md", "tvApp/src/main/assets/moved.md"]], 1
        )
        self.assertEqual(outputs, EVERYTHING)


class OverridesAndFailOpen(unittest.TestCase):
    def test_full_ci_label_forces_build(self):
        self.assertEqual(scope("README.md", labels=["full-ci"]), EVERYTHING)

    def test_unrelated_label_keeps_docs_skipped(self):
        self.assertEqual(scope("README.md", labels=["documentation"]), NOTHING)

    def test_feature_branch_into_main_forces_build(self):
        self.assertEqual(scope("README.md", head="feature/tv-subtitles"), EVERYTHING)

    def test_part_pr_into_feature_branch_stays_scoped(self):
        self.assertEqual(scope("README.md", base="feature/tv-subtitles", head="part-1"), NOTHING)

    def test_count_mismatch_fails_open_with_warning(self):
        reason, outputs, warn = SCOPE["decide"](set(), "main", "topic", [["README.md", ""]], 2)
        self.assertEqual((outputs, warn), (EVERYTHING, True), reason)

    def test_empty_file_list_fails_open(self):
        self.assertEqual(scope(expected=0), EVERYTHING)

    def test_api_caps_fail_open(self):
        paths = [f"docs/{n}.md" for n in range(3000)]
        self.assertEqual(scope(*paths), EVERYTHING)
        self.assertEqual(scope(*paths[:300], cap=300), EVERYTHING)
        self.assertEqual(scope(*paths[:299], cap=300), NOTHING)


class MergeQueue(unittest.TestCase):
    SHA1 = "0123456789abcdef0123456789abcdef01234567"
    SHA256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

    def test_extracts_pr_number_for_sha1_and_sha256_refs(self):
        self.assertEqual(SCOPE["queue_pr"](f"refs/heads/gh-readonly-queue/main/pr-42-{self.SHA1}"), "42")
        self.assertEqual(SCOPE["queue_pr"](f"refs/heads/gh-readonly-queue/main/pr-42-{self.SHA256}"), "42")

    def test_rejects_other_refs(self):
        for ref in (
            "",
            "refs/heads/main",
            f"refs/heads/gh-readonly-queue/main/pr-x-{self.SHA256}",
            "refs/heads/gh-readonly-queue/main/pr-42-abc",
            f"refs/heads/topic/pr-42-{self.SHA256}",
            f"refs/heads/gh-readonly-queue/main/pr-42-{self.SHA256}\n",
        ):
            with self.subTest(ref=ref):
                self.assertIsNone(SCOPE["queue_pr"](ref))


if __name__ == "__main__":
    unittest.main()
