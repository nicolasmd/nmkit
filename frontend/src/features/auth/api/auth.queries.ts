import {
  queryOptions,
  useMutation,
  useQuery,
  useQueryClient,
  type QueryClient,
} from "@tanstack/react-query"

import { onUnauthorized } from "@/shared/api/client"

import { authApi, type RegisterRequest } from "./auth.api"

export const authKeys = {
  me: ["auth", "me"] as const,
}

/** The session user (null when logged out); shared by hooks and route loaders. */
export const meQuery = queryOptions({
  queryKey: authKeys.me,
  queryFn: authApi.getMe,
})

export function useMe() {
  return useQuery(meQuery)
}

export function useLogin() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: authApi.login,
    onSuccess: async () => {
      // Nothing cached before login belongs to this user.
      queryClient.clear()
      await queryClient.fetchQuery(meQuery)
    },
  })
}

/**
 * Creates the account, then logs in with the same credentials (register opens no session).
 * Resolves to whether the login succeeded: once the account exists, a failed login must
 * not look like a failed signup (submitting again would answer "email already used").
 */
export function useRegister() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: async (body: RegisterRequest): Promise<{ loggedIn: boolean }> => {
      await authApi.register(body)
      try {
        await authApi.login({ email: body.email, password: body.password })
        return { loggedIn: true }
      } catch {
        return { loggedIn: false }
      }
    },
    onSuccess: async ({ loggedIn }) => {
      queryClient.clear()
      if (loggedIn) await queryClient.fetchQuery(meQuery)
    },
  })
}

export function useLogout() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: authApi.logout,
    onSettled: () => {
      queryClient.clear()
      queryClient.setQueryData(authKeys.me, null)
    },
  })
}

export function useUpdateProfile() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: authApi.updateProfile,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: authKeys.me }),
  })
}

export function useUpdateEmailPreferences() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: authApi.updateEmailPreferences,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: authKeys.me }),
  })
}

export function useResendEmailVerification() {
  return useMutation({ mutationFn: authApi.resendEmailVerification })
}

export function useVerifyEmail() {
  const queryClient = useQueryClient()

  return useMutation({
    mutationFn: authApi.verifyEmail,
    // The logged-in user (if any) is now verified.
    onSuccess: () => queryClient.invalidateQueries({ queryKey: authKeys.me }),
  })
}

/**
 * Session expired or revoked server-side: forget the user, protected routes redirect to login.
 * Called once at startup (app/App.tsx); returns the unsubscribe function.
 */
export function bindSessionToApiClient(queryClient: QueryClient) {
  return onUnauthorized(() => queryClient.setQueryData(authKeys.me, null))
}
