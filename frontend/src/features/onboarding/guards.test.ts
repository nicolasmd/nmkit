import { describe, expect, it } from "vitest"

import { acme, givenSession, loaderArgs, member, redirectOf } from "@/test/session"

import { redirectIfOnboarded } from "./guards"

type Args = Parameters<typeof redirectIfOnboarded>[0]

describe("redirectIfOnboarded", () => {
  it("shows onboarding to a user without an organization", async () => {
    givenSession(member, [])

    expect(await redirectOf(() => redirectIfOnboarded(loaderArgs<Args>("/onboarding")))).toBeNull()
  })

  it("sends a member back to the workspace", async () => {
    givenSession(member, [acme])

    expect(await redirectOf(() => redirectIfOnboarded(loaderArgs<Args>("/onboarding")))).toBe("/app")
  })

  it("lets a member add another organization", async () => {
    givenSession(member, [acme])

    expect(
      await redirectOf(() => redirectIfOnboarded(loaderArgs<Args>("/onboarding?new-organization"))),
    ).toBeNull()
  })

  it("leaves a missing session to requireSession", async () => {
    givenSession(null)

    expect(await redirectOf(() => redirectIfOnboarded(loaderArgs<Args>("/onboarding")))).toBeNull()
  })
})
