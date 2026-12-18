import { authKeys, type CurrentUser } from "@/features/auth"
import { type MyOrganization, organizationKeys } from "@/features/organizations"
import { queryClient } from "@/shared/api/query-client"

/** Test fixtures and helpers shared by guard and routing tests. */
export const member: CurrentUser = { id: "u1", email: "jane@acme.com", emailVerified: true }
export const platformAdmin: CurrentUser = { ...member, id: "u2", platformAdmin: true }
export const acme: MyOrganization = { id: "o1", name: "Acme", role: "ADMIN", status: "ACTIVE" }
export const globex: MyOrganization = { id: "o2", name: "Globex", role: "MEMBER", status: "ACTIVE" }

/** Seeds the cache as if the backend had answered: no network call is made. */
export function givenSession(user: CurrentUser | null, organizations: MyOrganization[] = []) {
  queryClient.clear()
  queryClient.setQueryData(authKeys.me, user)
  queryClient.setQueryData(organizationKeys.mine, organizations)
}

/** Runs a loader; returns the redirect target, or null when the page may render. */
export async function redirectOf(loader: () => unknown): Promise<string | null> {
  try {
    const result = await loader()
    if (result instanceof Response) return result.headers.get("Location")
    return null
  } catch (thrown) {
    if (thrown instanceof Response) return thrown.headers.get("Location")
    throw thrown
  }
}

/** Loader arguments for a URL (and route params), as React Router passes them. */
export function loaderArgs<Args>(url: string, params: Record<string, string> = {}): Args {
  return { request: new Request(`http://app${url}`), params, context: {} } as unknown as Args
}

/** An in-memory localStorage, installed with vi.stubGlobal("localStorage", memoryStorage()). */
export function memoryStorage(): Storage {
  const items = new Map<string, string>()
  return {
    get length() {
      return items.size
    },
    clear: () => items.clear(),
    getItem: (key) => items.get(key) ?? null,
    key: (index) => [...items.keys()][index] ?? null,
    removeItem: (key) => void items.delete(key),
    setItem: (key, value) => void items.set(key, String(value)),
  }
}
