import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"

import { readLastOrganizationId } from "@/features/organizations"
import {
  acme,
  givenSession,
  globex,
  loaderArgs,
  member,
  memoryStorage,
  platformAdmin,
  redirectOf,
} from "@/test/session"

import {
  canManageOrganization,
  hasOrganizationRole,
  hasPlatformAccess,
  requireOrganizationAccess,
  requirePlatformAccess,
} from "./index"

type OrganizationArgs = Parameters<typeof requireOrganizationAccess>[0]
const inOrganization = (organizationId: string) =>
  loaderArgs<OrganizationArgs>(`/app/${organizationId}`, { organizationId })

describe("platform permissions", () => {
  it("come from the identity only", () => {
    expect(hasPlatformAccess(platformAdmin)).toBe(true)
    expect(hasPlatformAccess(member)).toBe(false)
    expect(hasPlatformAccess(null)).toBe(false)
  })

  it("let a platform administrator into /platform", async () => {
    givenSession(platformAdmin)

    expect(await redirectOf(requirePlatformAccess)).toBeNull()
  })

  it("send anyone else back to the workspace", async () => {
    // Being ADMIN of an organization grants nothing on the platform.
    givenSession(member, [acme])

    expect(await redirectOf(requirePlatformAccess)).toBe("/app")
  })

  it("leave a missing session to requireSession", async () => {
    givenSession(null)

    expect(await redirectOf(requirePlatformAccess)).toBeNull()
  })
})

describe("organization permissions", () => {
  beforeEach(() => vi.stubGlobal("localStorage", memoryStorage()))
  afterEach(() => vi.unstubAllGlobals())

  it("depend on the role in that organization", () => {
    expect(canManageOrganization(acme)).toBe(true)
    expect(canManageOrganization(globex)).toBe(false)
    expect(hasOrganizationRole(globex, "ADMIN", "MEMBER")).toBe(true)
    expect(hasOrganizationRole(undefined, "MEMBER")).toBe(false)
  })

  it("let a member into their organization and remember it", async () => {
    givenSession(member, [acme, globex])

    expect(await redirectOf(() => requireOrganizationAccess(inOrganization("o2")))).toBeNull()
    expect(readLastOrganizationId()).toBe("o2")
  })

  it("send a user away from an organization they do not belong to", async () => {
    // Platform administrators included: the workspace is about memberships.
    givenSession(platformAdmin, [acme])

    expect(await redirectOf(() => requireOrganizationAccess(inOrganization("other")))).toBe("/app")
    expect(readLastOrganizationId()).toBeNull()
  })

  it("leave a missing session to requireSession", async () => {
    givenSession(null)

    expect(await redirectOf(() => requireOrganizationAccess(inOrganization("o1")))).toBeNull()
  })
})
