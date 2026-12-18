import { createMemoryRouter } from "react-router"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"

import { rememberLastOrganization } from "@/features/organizations"
import { acme, givenSession, globex, member, memoryStorage, platformAdmin } from "@/test/session"

import { routes } from "./routes"

/** Navigates like the browser would (loaders and redirects run, nothing renders); returns where it lands. */
async function land(url: string): Promise<string> {
  const router = createMemoryRouter(routes, { initialEntries: [url] })
  await router.initialize()
  // Wait for the initial navigation (and its redirects) to settle.
  await vi.waitFor(() => expect(router.state.initialized && router.state.navigation.state).toBe("idle"))
  const { pathname, search } = router.state.location
  router.dispose()
  return pathname + search
}

describe("navigation", () => {
  beforeEach(() => vi.stubGlobal("localStorage", memoryStorage()))
  afterEach(() => vi.unstubAllGlobals())

  describe("without a session", () => {
    beforeEach(() => givenSession(null))

    it.each(["/", "/app", "/app/o1/members", "/platform", "/onboarding"])("%s → /login", async (url) => {
      expect(await land(url)).toBe("/login")
    })

    it("shows the public pages", async () => {
      expect(await land("/signup")).toBe("/signup")
      expect(await land("/verify-email?token=t")).toBe("/verify-email?token=t")
    })
  })

  describe("as a member", () => {
    beforeEach(() => givenSession(member, [acme, globex]))

    it("opens the workspace of the first organization", async () => {
      expect(await land("/")).toBe("/app/o1")
    })

    it("reopens the last organization", async () => {
      rememberLastOrganization("o2")

      expect(await land("/app")).toBe("/app/o2")
    })

    it("reaches the pages of an organization they belong to", async () => {
      expect(await land("/app/o2/members")).toBe("/app/o2/members")
    })

    it("is sent away from another organization", async () => {
      expect(await land("/app/other/members")).toBe("/app/o1")
    })

    it("is sent away from the platform space", async () => {
      expect(await land("/platform")).toBe("/app/o1")
    })

    it("leaves the login page for the app", async () => {
      expect(await land("/login")).toBe("/app/o1")
    })

    it("lands in the app from the pre-/app URLs", async () => {
      expect(await land("/members")).toBe("/app/o1")
    })
  })

  describe("as a new user", () => {
    beforeEach(() => givenSession(member, []))

    it("goes through onboarding first", async () => {
      expect(await land("/")).toBe("/onboarding")
      expect(await land("/app/o1")).toBe("/onboarding")
    })
  })

  describe("as a platform administrator", () => {
    it("reaches the platform space, with or without an organization", async () => {
      givenSession(platformAdmin, [])
      expect(await land("/platform")).toBe("/platform")

      givenSession(platformAdmin, [acme])
      expect(await land("/platform")).toBe("/platform")
    })
  })
})
