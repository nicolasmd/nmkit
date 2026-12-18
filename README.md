# AI Platform — Docker starter

Initial Docker setup for local development of the new middleware:
- PostgreSQL 17
- Java 21 / Maven development container for Spring Boot
- Node.js 24 development container for React/Vite and shadcn/ui

This starter deliberately does not include application code or production images yet.

## 1. Initialise environment variables

```bash
cp .env.example .env
```

Edit `.env` and replace `POSTGRES_PASSWORD` with a local development password.

## 2. Start PostgreSQL

```bash
docker compose up -d postgres
docker compose ps
docker compose logs -f postgres
```

PostgreSQL is available from the host at `localhost:5433` by default.
From a container on the Compose network, use host `postgres` and port `5432`.

## 3. Start development containers

```bash
docker compose --profile dev up -d --build
```

The `backend-dev` and `frontend-dev` containers stay running as development environments.
Their source directories are bind-mounted from `./backend` and `./frontend`.

Open a shell in either container:

```bash
docker compose exec backend-dev bash
docker compose exec frontend-dev sh
```

## 4. Generate the applications

Generate the Spring Boot application into `./backend` using Spring Initializr.
Recommended starting dependencies: Spring Web, Validation, Spring Data JPA, PostgreSQL Driver,
Spring Security (when the authentication design is ready), and the migration tool selected for
the project.

Create the React application in `./frontend` with Vite and TypeScript. Then add shadcn/ui
according to its current installation guide.

Do not generate the applications into the Dockerfiles. The source code remains in the host
directories and is edited directly from VSCodium.

## First platform administrator

The administrator role is never granted through the public API. The first one is promoted at
backend startup from the `PLATFORM_ADMIN_EMAIL` variable:

1. Sign up in the app with the email address that will be the administrator.
2. Set `PLATFORM_ADMIN_EMAIL=that@address` in `.env`.
3. Recreate the backend container so it gets the variable
   (`docker compose --profile dev up -d backend-dev`), then start the backend again.
   The log shows `Platform admin bootstrap: user promoted to platform administrator`.

`GET /api/auth/me` then returns `platformAdmin: true`. Further administrators are granted
(and revoked) by an administrator: `POST` / `DELETE /api/admin/users/{userId}/platform-admin`.
In production it is the same variable; it can be left set (running it again changes nothing)
or removed once the administrator exists.

## 5. Stop / remove

```bash
docker compose down
```

This stops containers but keeps the PostgreSQL data volume.

To delete the database data as well (destructive):

```bash
docker compose down -v
```

## Notes

- The `dev` profile is optional. `docker compose up -d` starts only PostgreSQL.
- The backend and frontend images are development environments, not production images.
- Do not commit `.env` or credentials.
- The Compose network is private to this project; no external Traefik network is attached yet.
- Add production Dockerfiles and Traefik routing only after the application entry points and
  deployment topology are defined.
