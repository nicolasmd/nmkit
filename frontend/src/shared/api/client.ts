import createClient, { type Middleware } from "openapi-fetch"

import { ApiError } from "./errors"
import type { paths as AdminPaths } from "./admin.schema"
import type { paths } from "./schema"

/**
 * The single HTTP client of the app, typed from the backend OpenAPI contract:
 * the public document (schema.d.ts) and the platform administration one
 * (admin.schema.d.ts), both regenerated with `npm run api:generate`.
 *
 * Calls go to relative `/api/...` URLs: the frontend and the API share an
 * origin (Vite proxy in dev, reverse proxy in prod), so the session cookie
 * is sent without any CORS setup.
 *
 * Transport concerns are handled here, never in pages:
 * - CSRF: mutating requests carry the X-XSRF-TOKEN header, read from the
 *   XSRF-TOKEN cookie. The token is fetched on demand, and a 403 is retried
 *   once with a fresh one (a rejected request had no effect, so this is safe).
 * - Network failures become an ApiError with status 0.
 * - A 401 notifies `onUnauthorized` listeners (the session is gone).
 */

const CSRF_COOKIE = "XSRF-TOKEN"
const CSRF_HEADER = "X-XSRF-TOKEN"
const CSRF_ENDPOINT = "/api/auth/csrf"
const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS", "TRACE"])
/** A wrong password is not a lost session: these 401s are not broadcast. */
const CREDENTIAL_ENDPOINTS = new Set(["/api/auth/login", "/api/auth/me/password"])

export interface ApiClientOptions {
  baseUrl?: string
  fetch?: typeof globalThis.fetch
  readCookie?: (name: string) => string | undefined
}

type UnauthorizedListener = () => void

export function createApiClient(options: ApiClientOptions = {}) {
  const baseUrl = options.baseUrl ?? ""
  const fetchFn = options.fetch ?? ((input, init) => globalThis.fetch(input, init))
  const readCookie = options.readCookie ?? readDocumentCookie
  const unauthorizedListeners = new Set<UnauthorizedListener>()

  /** Requests made outside openapi-fetch (token, retry) still fail as ApiError. */
  async function send(input: RequestInfo, init?: RequestInit): Promise<Response> {
    try {
      return await fetchFn(input, init)
    } catch (error) {
      throw ApiError.network(error)
    }
  }

  // Only the in-flight request is shared: the cookie stays the source of truth,
  // since the backend may rotate the token (login, logout).
  let pendingCsrf: Promise<string> | null = null

  async function fetchCsrfToken(): Promise<string> {
    pendingCsrf ??= (async () => {
      try {
        const response = await send(baseUrl + CSRF_ENDPOINT, { credentials: "same-origin" })
        if (!response.ok) throw ApiError.fromResponse(response, await readBody(response))

        const token = readCookie(CSRF_COOKIE)
        if (!token) {
          throw new ApiError({ status: response.status, title: "CSRF token missing" })
        }
        return token
      } finally {
        pendingCsrf = null
      }
    })()
    return pendingCsrf
  }

  async function csrfToken(): Promise<string> {
    return readCookie(CSRF_COOKIE) ?? fetchCsrfToken()
  }

  // Copies of mutating requests, kept until their response arrives for a possible retry.
  const retryable = new Map<string, Request>()

  const csrfMiddleware: Middleware = {
    async onRequest({ request, id }) {
      if (SAFE_METHODS.has(request.method)) return

      request.headers.set(CSRF_HEADER, await csrfToken())
      retryable.set(id, request.clone())
      return request
    },

    async onResponse({ response, id }) {
      const copy = retryable.get(id)
      retryable.delete(id)
      if (!copy || response.status !== 403) return

      copy.headers.set(CSRF_HEADER, await fetchCsrfToken())
      return send(copy)
    },

    onError({ error, id }) {
      retryable.delete(id)
      return error instanceof ApiError ? error : ApiError.network(error)
    },
  }

  const unauthorizedMiddleware: Middleware = {
    onResponse({ response, schemaPath }) {
      if (response.status === 401 && !CREDENTIAL_ENDPOINTS.has(schemaPath)) {
        unauthorizedListeners.forEach((listener) => listener())
      }
    },
  }

  const client = createClient<paths & AdminPaths>({ baseUrl, fetch: fetchFn, credentials: "same-origin" })
  // Middlewares run onRequest in order and onResponse in reverse order:
  // the 401 check sees the final response, after any CSRF retry.
  client.use(unauthorizedMiddleware, csrfMiddleware)

  return {
    client,
    /** Subscribes to lost-session events; returns the unsubscribe function. */
    onUnauthorized(listener: UnauthorizedListener): () => void {
      unauthorizedListeners.add(listener)
      return () => unauthorizedListeners.delete(listener)
    },
  }
}

/**
 * Resolves an openapi-fetch call to its data, or throws an ApiError.
 * Endpoint functions wrap every call with it, so callers only see data or errors.
 */
export async function unwrap<T>(
  call: Promise<{ data?: T; error?: unknown; response: Response }>,
): Promise<T> {
  const { data, error, response } = await call
  if (!response.ok) throw ApiError.fromResponse(response, error)
  return data as T
}

function readDocumentCookie(name: string): string | undefined {
  if (typeof document === "undefined") return undefined

  const prefix = `${name}=`
  const cookie = document.cookie.split("; ").find((part) => part.startsWith(prefix))
  return cookie ? decodeURIComponent(cookie.slice(prefix.length)) : undefined
}

async function readBody(response: Response): Promise<unknown> {
  try {
    return await response.json()
  } catch {
    return undefined
  }
}

const apiClient = createApiClient()

export const api = apiClient.client
export const onUnauthorized = apiClient.onUnauthorized
