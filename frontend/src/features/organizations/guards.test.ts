import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"

import { acme, givenSession, globex, member, memoryStorage, redirectOf } from "@/test/session"

import { redirectToActiveOrganization } from "./guards"
import { rememberLastOrganization } from "./last-organization"

describe("redirectToActiveOrganization (/app)", () => {
  beforeEach(() => vi.stubGlobal("localStorage", memoryStorage()))
  afterEach(() => vi.unstubAllGlobals())

  it("sends a user without an organization to onboarding", async () => {
    givenSession(member, [])

    expect(await redirectOf(redirectToActiveOrganization)).toBe("/onboarding")
  })

  it("opens the first organization by default", async () => {
    givenSession(member, [acme, globex])

    expect(await redirectOf(redirectToActiveOrganization)).toBe("/app/o1")
  })

  it("reopens the last organization used", async () => {
    givenSession(member, [acme, globex])
    rememberLastOrganization("o2")

    expect(await redirectOf(redirectToActiveOrganization)).toBe("/app/o2")
  })

  it("ignores a remembered organization the user no longer belongs to", async () => {
    givenSession(member, [acme])
    rememberLastOrganization("gone")

    expect(await redirectOf(redirectToActiveOrganization)).toBe("/app/o1")
  })

  it("leaves a missing session to requireSession", async () => {
    givenSession(null)

    expect(await redirectOf(redirectToActiveOrganization)).toBeNull()
  })
})
