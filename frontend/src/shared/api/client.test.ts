import { beforeEach, describe, expect, it, vi } from "vitest"

import { createApiClient, unwrap } from "./client"
import { ApiError } from "./errors"

const BASE = "http://test"

/** A fake backend: records requests, issues CSRF tokens through a cookie jar. */
function setup(handler: (request: Request) => Response | Promise<Response>) {
  const jar: Record<string, string> = {}
  const requests: Request[] = []
  let issued = 0

  const fetch = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const request = new Request(input, init)
    requests.push(request)
    if (new URL(request.url).pathname === "/api/auth/csrf") {
      jar["XSRF-TOKEN"] = `token-${++issued}`
      return new Response(null, { status: 204 })
    }
    return handler(request)
  })

  const { client, onUnauthorized } = createApiClient({
    baseUrl: BASE,
    fetch,
    readCookie: (name) => jar[name],
  })
  return { client, onUnauthorized, jar, requests }
}

const json = (body: unknown, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": status < 400 ? "application/json" : "application/problem+json" },
  })

const paths = (requests: Request[]) => requests.map((r) => `${r.method} ${new URL(r.url).pathname}`)

describe("api client", () => {
  let backend: ReturnType<typeof setup>

  describe("CSRF", () => {
    beforeEach(() => {
      backend = setup(() => json({ email: "a@b.c" }))
    })

    it("sends no CSRF token on safe requests", async () => {
      await backend.client.GET("/api/auth/me")

      expect(paths(backend.requests)).toEqual(["GET /api/auth/me"])
      expect(backend.requests[0].headers.has("X-XSRF-TOKEN")).toBe(false)
    })

    it("fetches a token before the first mutating request", async () => {
      await unwrap(backend.client.POST("/api/auth/login", { body: { email: "a@b.c", password: "x" } }))

      expect(paths(backend.requests)).toEqual(["GET /api/auth/csrf", "POST /api/auth/login"])
      expect(backend.requests[1].headers.get("X-XSRF-TOKEN")).toBe("token-1")
    })

    it("reuses the token from the cookie", async () => {
      backend.jar["XSRF-TOKEN"] = "existing"

      await backend.client.POST("/api/auth/logout")

      expect(paths(backend.requests)).toEqual(["POST /api/auth/logout"])
      expect(backend.requests[0].headers.get("X-XSRF-TOKEN")).toBe("existing")
    })

    it("shares one token fetch between concurrent requests", async () => {
      await Promise.all([backend.client.POST("/api/auth/logout"), backend.client.POST("/api/auth/logout")])

      expect(paths(backend.requests).filter((p) => p.endsWith("/csrf"))).toHaveLength(1)
    })
  })

  it("retries a 403 once with a fresh token, body included", async () => {
    backend = setup(async (request) =>
      request.headers.get("X-XSRF-TOKEN") === "stale"
        ? json({ title: "Invalid CSRF token" }, 403)
        : json({ email: (await request.json()).email }),
    )
    backend.jar["XSRF-TOKEN"] = "stale"

    const data = await unwrap(
      backend.client.POST("/api/auth/login", { body: { email: "a@b.c", password: "x" } }),
    )

    expect(data).toEqual({ email: "a@b.c" })
    expect(paths(backend.requests)).toEqual([
      "POST /api/auth/login",
      "GET /api/auth/csrf",
      "POST /api/auth/login",
    ])
    expect(backend.requests[2].headers.get("X-XSRF-TOKEN")).toBe("token-1")
  })

  it("gives up after one retry on a real 403", async () => {
    backend = setup(() => json({ title: "Forbidden" }, 403))

    const call = unwrap(backend.client.POST("/api/auth/logout"))

    await expect(call).rejects.toMatchObject({ status: 403, title: "Forbidden" })
    expect(paths(backend.requests).filter((p) => p.startsWith("POST"))).toHaveLength(2)
  })

  it("turns a problem response into an ApiError with field errors", async () => {
    backend = setup(() =>
      json(
        {
          title: "Invalid request",
          detail: "One or more fields are invalid.",
          status: 400,
          errors: [{ field: "email", message: "must be a well-formed email address" }],
        },
        400,
      ),
    )

    const error = await unwrap(
      backend.client.POST("/api/auth/login", { body: { email: "nope", password: "x" } }),
    ).catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({
      status: 400,
      detail: "One or more fields are invalid.",
      fieldErrors: [{ field: "email", message: "must be a well-formed email address" }],
    })
  })

  it("reads retryAfterSeconds on a 429", async () => {
    backend = setup(() => json({ title: "Too many attempts", retryAfterSeconds: 42 }, 429))

    await expect(
      unwrap(backend.client.POST("/api/auth/login", { body: { email: "a@b.c", password: "x" } })),
    ).rejects.toMatchObject({ status: 429, retryAfterSeconds: 42 })
  })

  it("turns a network failure into an ApiError with status 0", async () => {
    backend = setup(() => {
      throw new TypeError("Failed to fetch")
    })

    await expect(unwrap(backend.client.GET("/api/auth/me"))).rejects.toMatchObject({ status: 0 })
  })

  it("notifies a lost session, but not a wrong password", async () => {
    backend = setup(() => json({ title: "Authentication required" }, 401))
    const listener = vi.fn()
    backend.onUnauthorized(listener)

    await backend.client.POST("/api/auth/login", { body: { email: "a@b.c", password: "bad" } })
    expect(listener).not.toHaveBeenCalled()

    await backend.client.GET("/api/auth/me")
    expect(listener).toHaveBeenCalledOnce()
  })
})
