# Agent Instructions

Before any implementation task, read [PROJECT_MEMORY.md](PROJECT_MEMORY.md) and [README.md](README.md).

Treat [PROJECT_MEMORY.md](PROJECT_MEMORY.md) as the canonical continuation-memory file. It may be used as context by Copilot, ChatGPT, Claude, DeepSeek, Mistral, or another IDE/LLM.

Follow the mandatory workflow in `PROJECT_MEMORY.md`:

1. Sync it against the live repository and tests.
2. Implement only the first unfinished roadmap feature.
3. Add focused tests.
4. Run focused tests and the full Maven suite.
5. Update `PROJECT_MEMORY.md` and `README.md` after success.
6. Report the next remaining feature.

Do not overwrite runtime data or delete database/download files as a test convenience.

Use the project-relative Maven Wrapper:

- Windows PowerShell: `.\mvnw.cmd test`
- Git Bash: `./mvnw test`
