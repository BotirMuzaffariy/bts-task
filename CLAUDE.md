# CLAUDE.md

@AGENTS.md

## Sub-agents

The main session orchestrates and delegates focused work to the agents in [`.claude/agents/`](.claude/agents):

| Agent | Model | Role | Writes code? |
|---|---|---|---|
| [`kmp-developer`](.claude/agents/kmp-developer.md) | sonnet | Implements a scoped slice of work | yes |
| [`kmp-tester`](.claude/agents/kmp-tester.md) | sonnet | Writes and runs `commonTest` tests for that slice | tests only |
| [`kmp-code-reviewer`](.claude/agents/kmp-code-reviewer.md) | opus | Reviews architecture, MVI, naming, clean code | no (report) |
| [`kmp-bug-hunter`](.claude/agents/kmp-bug-hunter.md) | opus | Hunts lifecycle, leak, concurrency, edge-case bugs | no (report) |
