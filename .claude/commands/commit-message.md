---
description: Draft a commit message for the uncommitted changes (does not commit)
---

Read `git status --short`, `git diff HEAD` and every new file. Then draft one commit message for the uncommitted changes:

- First line: `<type>: <summary>`, imperative mood, at most 72 characters. The type is `test`, `refactor`, `feat`, `build`, `docs` or `chore`.
- Body, only when the diff does not explain itself: why the change was made, and which decision or assumption it carries.
- Last line: a `Co-Authored-By:` trailer naming the AI model that made the change, in the form Claude Code uses for its own commits.

If the changes are more than one logical change, say so and draft one message per commit.

Print the message in a code block. Do not stage, commit or push.
