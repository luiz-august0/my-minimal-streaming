<!-- SPECKIT START -->
Active feature: 001-streaming-video-mvp. For technologies, project structure,
shell commands and other important context, read the current plan at
`specs/001-streaming-video-mvp/plan.md` (and its research.md, data-model.md,
contracts/, quickstart.md).

Backend changes go in `api/` and MUST follow `api/AGENTS.md` + `api/.claude/rules/`
(Clean Arch + DDD, Quarkus, suffixes, `inbound → core ← infra`, ports `*GTW`).
Frontend changes go in `client/` and MUST follow `client/AGENTS.md` +
`client/.claude/rules/` (Next.js App Router, TanStack Query, shadcn, Zod domain
types, no `fetch` outside `core/services`).
<!-- SPECKIT END -->
