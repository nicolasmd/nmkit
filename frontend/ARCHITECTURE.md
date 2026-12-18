# Frontend architecture

React 19 · TypeScript · Vite · React Router · TanStack Query · openapi-fetch · Tailwind CSS 4 · shadcn/ui (Base UI).

The app has two independent spaces on top of one shared foundation:

| Space | URL | For | Guard |
|---|---|---|---|
| **Workspace** | `/app/:organizationId/...` | members of client organizations | session + membership of the organization in the URL |
| **Platform** | `/platform/...` | platform administrators | session + platform role |

Login, signup, email verification and onboarding sit outside both spaces.

## Layers

```
src/
├── app/        providers, router (one file per space), startup wiring
├── pages/      one screen per route, grouped by space: auth/, workspace/, platform/
├── layouts/    the shell of each space: auth/, workspace/, platform/ (sidebar, header, navigation.ts)
├── features/   one folder per feature, public API in index.ts
└── shared/     api client, UI kit (shadcn), generic components, hooks, lib, app config
```

Dependencies only point **right to left** in `app → pages → layouts → features → shared`:

| Layer | May import |
|---|---|
| `shared` | `shared` only |
| `features/<x>` | `shared`, and other features **through their index** (`@/features/<y>`) |
| `layouts` | `shared`, feature indexes |
| `pages` | `shared`, feature indexes, `layouts` |
| `app` | everything (feature indexes only) |

ESLint enforces these rules (`no-restricted-imports` in `eslint.config.js`). Inside a feature, imports are relative (`./api/...`). Tests may import anything from their own folder.

## Features

A feature groups everything about one capability, and only the folders it needs:

```
features/<name>/
├── api/          <name>.api.ts (typed calls) and <name>.queries.ts (query keys, queryOptions, hooks)
├── components/   React components of the feature
├── guards.ts     route loaders, when the feature protects routes
└── index.ts      public API: the only entry point for other layers
```

Current features (all **core**, meaning reusable in any project built on the kit):

| Feature | Responsibility |
|---|---|
| `auth` | session user (`useMe`, `meQuery`), login/signup/logout, profile mutations, `requireSession`, `SessionBoundary`, `UserMenu` |
| `organizations` | the user's organizations, the active one (`useActiveOrganization`), org-scoped query keys, switcher |
| `onboarding` | profile → verify email → first organization |
| `access` | platform permissions and organization permissions, and the guards that enforce them |

**Business modules** (agents, conversations, knowledge base, connectors, analytics, monitoring) will be `features/<module>` folders too. Each gets a flag in `shared/config/app-config.ts`, its routes in a space's routes file, and its entries in that space's `navigation.ts`. Core features never import business modules.

### Calling the API

- `shared/api/client.ts` is the only HTTP client (openapi-fetch). It handles CSRF, network errors as `ApiError`, and 401 broadcasting. It is typed from `schema.d.ts` (public API) and `admin.schema.d.ts` (`/api/admin/*`). Regenerate both with `npm run api:generate` and never edit them by hand.
- A feature wraps each call in `<name>.api.ts` with `unwrap(...)`, so callers get data or an `ApiError`.
- `<name>.queries.ts` exports the query keys, the `queryOptions` (shared by hooks and loaders) and the hooks.
- Add a repository, use case or domain layer only when a feature has real logic to isolate (orchestration, client-side rules). Plain CRUD does not need one.

## Identity, organizations and permissions

| Concept | Source | Access |
|---|---|---|
| Identity | `GET /api/auth/me` | `useMe()` / `meQuery` |
| Accessible organizations | `GET /api/organizations` | `useMyOrganizations()` |
| Active organization | the `:organizationId` URL segment | `useActiveOrganization()` (workspace only) |
| Organization permissions | the role in **that** organization (`ADMIN`, `MEMBER`) | `hasOrganizationRole`, `canManageOrganization` |
| Platform permissions | the identity (`platformAdmin`) | `hasPlatformAccess`, `requirePlatformAccess` |

- Platform permissions never depend on the active organization, and organization roles grant nothing on the platform.
- The UI only hides what a user cannot do. **The backend checks every request.**
- The URL is the source of truth for the active organization: each tab can work in a different one, and links can be shared. `/app` reopens the last organization used in this browser (localStorage hint), or else the first one.
- **Cache:** every query reading one organization's data must start its key with `organizationKeys.scoped(organizationId)`. Switching organization then never mixes cached data. Login and logout clear the whole cache.

## Routing

`app/router/routes.tsx` assembles the tree; each space has its own branch file (`workspace.routes.tsx`, `platform.routes.tsx`).

- Guards are React Router **loaders** (`requireSession`, `requireOrganizationAccess`, `requirePlatformAccess`, …). Loaders of nested routes run in parallel, so a nested guard returns `null` when there is no session and lets `requireSession` redirect.
- The `SessionBoundary` and `ActiveOrganizationBoundary` components handle state lost while a page is open (logout, 401, membership removed).
- A page's header title comes from the route `handle`: `handle: page("Members")`.

**To add a page:** create the page in `pages/<space>/`, add its route to the space's routes file, and add its entry to `layouts/<space>/navigation.ts`.

## Customization (starter kit)

The kit is meant to be cloned and edited, not configured through an override system.

- **Product settings:** `shared/config/app-config.ts` holds the product name, logo and optional features. A disabled feature has no routes and no navigation entries.
- **Theme:** `src/index.css` holds the CSS variables of the shadcn/ui theme (colors, radius, fonts). `components.json` points `shadcn add` to `shared/ui`.
- **Composition:** layouts compose features through props and children. For example, each space passes its own entries to `<UserMenu>`, and the `OrganizationSwitcher` receives the URL of its "new organization" action.

## Decisions

1. **Feature-first with a light layer model, not a full hexagonal front.** The backend owns the business rules; the front mostly shows and edits them. Extra layers wait for a feature that needs them.
2. **Two layouts, no shared conditional shell.** Workspace and Platform share primitives (`shared/ui`, `SidebarNav`, `LayoutHeader`, `UserMenu`), not a layout full of `if (admin)`.
3. **Active organization in the URL** (`/app/:organizationId`). Org-scoped endpoints take the id in their path, so the URL, the API call and the cache key all carry it.
4. **Platform and organization permissions are separate modules** (`features/access`). Each new platform role, or permission list from the backend, changes one file.
5. **Admin API in a separate generated schema.** The backend publishes `/api/admin/*` in its own OpenAPI group. One client is typed with both, so CSRF and session handling stay in one place.
6. **Import rules with core ESLint**, with no extra dependency.
7. **No Redux or Zustand.** Server state lives in TanStack Query, and the active organization lives in the URL.

## Backend needs (not implemented)

- **Several platform roles** (e.g. support): `/api/auth/me` exposes only `platformAdmin: boolean`. A `platformRoles: string[]` field would be needed.
- **`OWNER` role:** organizations have `ADMIN` and `MEMBER` only.
- **Fine-grained permissions:** today the front derives them from the role. A `permissions` list in `MyOrganization` would avoid duplicating rules.
- **Platform monitoring and settings:** no endpoint yet. The admin API covers users, organizations, onboarding emails and the audit log.
- **Business modules** (agents, conversations, knowledge base, connectors, analytics): no endpoint yet.

## Commands

Run them in the `frontend-dev` container (`docker compose exec frontend-dev sh`):

```
npm run dev            # Vite, proxies /api to the backend
npx tsc -b             # type check
npm run lint           # ESLint, including the import rules
npm test               # Vitest: API client, guards, navigation
npm run build
npm run api:generate   # regenerate schema.d.ts and admin.schema.d.ts from the running backend
```
