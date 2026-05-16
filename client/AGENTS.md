# AGENTS.md — App client (template)

Context guide for AI agents (Claude Code) working in this repository.
For reusable generic rules across other Next.js projects, see `.claude/rules/` (loaded via `CLAUDE.md` at the root).

---

## 1. Overview

- **Project**: Minimal Next.js client template.
- **Stack**: Next.js 14 (App Router) + React 18 + strict TypeScript + Tailwind v4 + shadcn/ui (style "new-york") + TanStack Query v5 + react-hook-form + Zod v4 + NextAuth v4.
- **Product language**: pt-BR (UI messages, toasts, validations).
- **Path alias**: `@/*` maps to `src/*`.
- **Package manager**: `yarn` (lockfile present). Scripts: `yarn dev`, `yarn build`, `yarn start`, `yarn lint`.

---

## 2. Folder layout

```
src/
├── app/                          # Next.js App Router
│   ├── layout.tsx                # Root layout (global providers)
│   ├── globals.css               # Tailwind + tokens
│   ├── api/auth/[...nextauth]/   # NextAuth handler (placeholder)
│   ├── (protected)/              # Route group — requires session
│   │   ├── layout.tsx            # AuthProvider + LayoutProvider + Sidebar
│   │   └── page.tsx              # Placeholder home
│   └── (unprotected)/            # Route group — public
│       ├── layout.tsx
│       └── login/page.tsx        # Placeholder login form
├── components/
│   ├── ui/                       # shadcn primitives — do NOT hand-edit
│   └── customized/               # Project-wide wrappers (Input, Select, DataTable, ...)
├── core/
│   ├── http/                     # HttpClient (fetch + Bearer token via cookie)
│   └── services/<domain>/        # Service Layer — only bridge to the backend
├── types/
│   ├── api.ts                    # Generic HTTP/error types
│   ├── general.ts                # Shared constants (regex, etc.)
│   └── domains/<domain>.ts       # Zod schemas + domain types (z.infer)
├── helpers/                      # cn, formatters, masks, toast, converters, general
├── hooks/                        # useConfirmation, useMobile
├── modules/                      # adapters/declarations for external libs (next-auth.d.ts)
└── providers/                    # AuthProvider, LayoutProvider, QueryClientProvider, ThemeProvider
```

---

## 3. Routing (App Router)

- **Route groups** `(protected)` and `(unprotected)` separate pages that require a NextAuth session. **Every new private page goes inside `(protected)/`.**
- **`_components` folders** within any route are ignored by the Next router (`_` prefix). Use them for components local to that route.
- **Route-local components** follow **Atomic Design** inside `_components/`:
  - `atoms/` — minimal cards/buttons without domain rules.
  - `molecules/` — atom composition with little logic.
  - `organisms/` — modals, steps, sections with logic and queries/mutations.
  - `pages/` (optional) — "view" composition decoupled from `page.tsx`.
- **Components shared across routes of the same group** go in `app/(<group>)/_components/` in the same atomic structure.
- **Cross-feature global components** go in `src/components/customized/`.
- Dynamic routes use `[param]` (e.g. `inscricao/[id]/page.tsx`).

---

## 4. Authentication

- NextAuth v4 with `credentials` provider, handler in `src/app/api/auth/[...nextauth]/`.
- Session exposed via `useSession()` (wrapped by `NextSessionProvider` in the root layout).
- `accessToken` is read by `httpClient` from the **`accessToken` cookie** (see `core/http/httpClient.ts`). HttpClient auto-injects `Authorization: Bearer <token>` on authenticated calls.
- `(protected)/layout.tsx` wraps with `AuthProvider`, which:
  - Fetches fresh user data via `getCurrentUser()` on mount.
  - Updates the session via `update({ ...session, user: { ... } })`.
  - `signOut` + redirect to `/login` on expired session.
  - Uses `useRef(hasInitialized)` for idempotency.
- `(unprotected)/layout.tsx` redirects to `/` if authenticated.
- Session types are extended in `src/modules/next-auth.d.ts`.

The login service and `getCurrentUser` are **stubs** — wire them to your real backend.

---

## 5. Service Layer (Core / API Service Layer)

**Rule:** components **never** call `fetch` directly. Every integration goes through `src/core/services/<domain>/<thing>Service.ts`.

- HttpClient configured in `core/http/httpClient.ts`. Pre-instantiated clients:
  - `apiClient` — `${NEXT_PUBLIC_API}/api/v1` authenticated (via cookie).
  - `publicApiClient` — `${NEXT_PUBLIC_API}/api/v1` without token (login/recovery).
- HTTP errors are thrown as `HttpError` (`core/http/httpError.ts`).
- **Service function pattern**:
  ```ts
  export async function getCurrentUser(): Promise<UserType> {
    const { data } = await apiClient.get<UserType>(`/user/current`);
    return data;
  }
  ```
- When the response is sensitive or untrusted, validate with Zod:
  ```ts
  return UserSchema.parse(data);
  ```
- Services export **pure functions** — no React, no hooks, no `useQuery`. Hooks live in components.

---

## 6. Domain types (`src/types/domains/`)

- **One file per domain** (`auth.ts`, `user.ts`, ...).
- **Pattern**: declare a Zod schema and derive the TS type:
  ```ts
  export const userSchema = z.object({ ... });
  export type UserType = z.infer<typeof userSchema>;
  ```
- Request/response schemas and form schemas live together in the same domain file when they refer to the same aggregate.
- Zod error messages are in **pt-BR**, geared toward the end user.
- **No `any`.** In rare unavoidable cases prefer `unknown` + narrowing.

---

## 7. Data fetching (TanStack Query)

- `QueryClient` instantiated in `src/providers/QueryClientProvider.tsx` with `staleTime: 5min`, `refetchOnWindowFocus: false`, `retry: 1`.
- **Reads** → `useQuery`. **Mutations** → `useMutation`.
- **Query keys**: arrays starting with the domain + identifiers.
- Use `enabled: !!session?.user?.id` to avoid premature firing.
- **Every mutation must have `onSuccess` and `onError`** with sonner toast.
- For standardized HTTP errors use `handlerHttpError(error)` from `helpers/toast.ts`.
- After mutations that affect cached data, invalidate via `queryClient.invalidateQueries(...)`.

---

## 8. Forms

- **Always** `react-hook-form` + `zodResolver(<schema>)`. The schema comes from `types/domains/<domain>.ts`.
- Submit fires a `useMutation`: `handleSubmit((data) => mutation.mutate(data))`.
- Project inputs (`@/components/customized/Input`, `PasswordInput`, `DatePicker`, etc.) already accept `error` and `errorMessage`.

---

## 9. UI components

- **shadcn primitives** live in `src/components/ui/`. **Do not** hand-edit; reinstall/update via shadcn CLI.
- **Project wrappers** live in `src/components/customized/`. Use them instead of primitives when a customized version exists.
- For confirmations use the `useConfirmation` hook (`src/hooks/useConfirmation.ts`).
- Styling: **Tailwind only** + `cn()` from `@/helpers/cn`.
- Icons: **lucide-react**.

---

## 10. Server vs. Client Components

- App Router renders Server Components **by default**. **Use SSR/Server Components whenever possible** — files without hooks, events or browser APIs don't need `"use client"`.
- Components using `useState`, `useEffect`, `useForm`, `useQuery`, `useSession`, `useRouter` (from `next/navigation`), browser APIs or Context **must** start with `"use client"`.
- Do not import client-only modules (e.g. `next-auth/react`) in Server Components.

---

## 11. Useful commands

| Command | Description |
| --- | --- |
| `yarn dev` | Dev server (port 3000 by default). |
| `yarn build` | Production build. |
| `yarn lint` | ESLint. Resolve warnings before opening a PR. |
| `npx shadcn@latest add <component>` | Add/update a shadcn primitive. |

Environment variables (`.env.example`):
- `NEXT_PUBLIC_API` — API base URL (HttpClient prefixes with `/api/v1`).
- `NEXTAUTH_URL`, `NEXTAUTH_SECRET` — NextAuth.

---

## 12. Code conventions (summary)

- **Strict TypeScript.** `any` is forbidden — use `unknown` + narrowing or generics.
- **Short relative imports.** Use `@/...` instead of `../../../`.
- **User messages in pt-BR**, identifiers in English when possible — match the existing local convention.
- **Names**:
  - Components: `PascalCase` in a file `PascalCase.tsx`.
  - Hooks: `useXxx` in `useXxx.ts`.
  - Services: `<verb><Resource>` exported from `<domain>Service.ts`.
  - Zod schemas: `<thing>Schema`. Derived type: `<Thing>Type`.
- **No obvious comments.** Comment only the non-trivial "why".
- **Do not create `.md` files** without explicit user request.

---

## 13. Common tasks

### Add a new protected page
1. Create `src/app/(protected)/<route>/page.tsx` (`"use client"` if it uses hooks).
2. Local components in `src/app/(protected)/<route>/_components/{atoms,molecules,organisms,pages}/`.
3. Schema + types in `src/types/domains/<domain>.ts`.
4. API functions in `src/core/services/<domain>/<resource>Service.ts` using `apiClient`.
5. List via `useQuery`; actions via `useMutation` + toasts.

### Add a field to a form
1. Extend the Zod schema in `types/domains/<domain>.ts`.
2. Add the control (`<Input />`) referencing `errors.<field>?.message`.
3. If the field needs a mask, use helpers in `helpers/masks.ts`.

---

## 14. Don't

- ❌ Do not call `fetch` or `axios` outside `src/core/`.
- ❌ Do not duplicate types that already exist in `types/domains/`.
- ❌ Do not create a "form-only" schema if a reusable domain schema exists.
- ❌ Do not hand-edit `src/components/ui/*` (generated by the shadcn CLI).
- ❌ Do not add `any`. Do not disable ESLint rules without a comment explaining why.
- ❌ Do not create new route groups without alignment — `(protected)`/`(unprotected)` cover today's needs.
- ❌ Do not introduce new state managers (Redux/Zustand). The project uses React Context + TanStack Query.
- ❌ Do not store tokens in `localStorage` — the accessToken lives in a cookie, read by the HttpClient.
