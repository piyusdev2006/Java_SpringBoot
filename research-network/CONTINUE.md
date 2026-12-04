# Continue Project Development

Point a new IDE, ChatGPT, Claude, DeepSeek, Mistral, or other coding agent to this file and give the following instruction:

```text
Read CONTINUE.md first. Then read PROJECT_MEMORY.md and README.md, synchronize
with the live repository and tests, and follow AGENTS.md.

Implement only the first unfinished feature from PROJECT_MEMORY.md. Add focused
tests, run the focused tests and the full Maven suite, update PROJECT_MEMORY.md
and README.md after success, and report the next remaining feature.

Before any edit:
1. Inspect the live source and tests because they are authoritative over memory.
2. Run the project test baseline.
3. Identify one falsifiable implementation hypothesis and the cheapest validation.
4. Do not change runtime database or download data as test cleanup.

Required validation commands:
- Windows PowerShell: .\mvnw.cmd test
- Git Bash: ./mvnw test

Keep the project vision clear: build a trustworthy decentralized research-file
distribution foundation first, then add the research catalogue, discovery,
users, permissions, provenance, and collaboration layers.

Do not mark a feature complete until it compiles and focused/full tests prove
its behavior.
```

For follow-up turns, use:

```text
Continue with the next unfinished feature from PROJECT_MEMORY.md.
```
