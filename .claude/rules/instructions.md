---
description: "How to maintain CLAUDE.md, .claude/rules/, .claude/skills/, and project docs."
paths:
  - "CLAUDE.md"
  - ".claude/**/*"
  - "docs/**/*"
---

# Changing these instructions and docs

Loaded when you edit `CLAUDE.md`, `.claude/`, or `docs/`.

## Authority

- Project rules are changed by the owner (`biafra23`), never silently by a PR
  author. A review comment requesting a policy or architecture change gets
  the verdict *Deferred* for the owner to decide.
- Record explicit owner decisions concisely with their date and PR/issue
  number when applicable.

## Layout

- **`CLAUDE.md`** is always loaded. Keep it short (~150–200 lines) with the
  executive summary of every standing rule and pointers to `.claude/rules/`
  and `.claude/skills/`. Add a line here only when every session must see it.
- **`.claude/rules/<area>.md`** holds full rules for one area. Always include
  YAML frontmatter with `description` and `paths:` globs relative to the repo
  root so rules load only when relevant.
- **`.claude/skills/<name>/SKILL.md`** holds a task workflow or role
  briefing. Include `name` and `description` in YAML frontmatter. Keep skills
  concise and actionable.

## Style & language

- Everything in these files and on GitHub is in **English**.
- Use short, direct sentences — one rule per bullet, stating the rule before
  its rationale.
- Keep references to files, Gradle tasks, package names, and workflow names
  aligned with the actual repository tree.
