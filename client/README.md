# app-client

Minimal Next.js + shadcn + TanStack Query + react-hook-form + Zod + NextAuth template.

## Getting started

```bash
yarn install
cp .env.example .env
yarn dev
```

Open [http://localhost:3000](http://localhost:3000).

## Stack

- Next.js 14 (App Router) + React 18 + strict TypeScript
- Tailwind v4 + shadcn/ui (style "new-york")
- TanStack Query v5
- react-hook-form + Zod v4
- NextAuth v4

## Reading order for agents

- `CLAUDE.md` — entry point for Claude Code.
- `AGENTS.md` — project-specific guide.
- `.claude/rules/` — reusable generic rules (apply to any Next.js project with this stack).

## Useful commands

```bash
yarn dev     # dev server on port 3000
yarn build   # production build
yarn start   # serve the build
yarn lint    # eslint
```
