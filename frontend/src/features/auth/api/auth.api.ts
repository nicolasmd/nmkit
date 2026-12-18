import { api, unwrap } from "@/shared/api/client"
import { isApiError } from "@/shared/api/errors"
import type { components } from "@/shared/api/schema"

export type LoginRequest = components["schemas"]["LoginRequest"]
export type RegisterRequest = components["schemas"]["CreateUserRequest"]
export type CurrentUser = components["schemas"]["GetCurrentUserResult"]
export type UpdateProfileRequest = components["schemas"]["UpdateUserRequest"]

export const authApi = {
  /** Creates the account; does not open a session. */
  register: (body: RegisterRequest) => unwrap(api.POST("/api/auth/register", { body })),

  login: (body: LoginRequest) => unwrap(api.POST("/api/auth/login", { body })),

  logout: () => unwrap(api.POST("/api/auth/logout")),

  updateProfile: (body: UpdateProfileRequest) => unwrap(api.PATCH("/api/auth/me", { body })),

  updateEmailPreferences: (marketingEmails: boolean) =>
    unwrap(api.PUT("/api/auth/me/email-preferences", { body: { marketingEmails } })),

  /** Sends a new verification link to the logged-in user. */
  resendEmailVerification: () => unwrap(api.POST("/api/auth/me/verify-email/resend")),

  /** Public: confirms the address with the token from the email link. */
  verifyEmail: (token: string) => unwrap(api.POST("/api/auth/verify-email", { body: { token } })),

  /** The logged-in user, or null when there is no session. */
  async getMe(): Promise<CurrentUser | null> {
    try {
      return await unwrap(api.GET("/api/auth/me"))
    } catch (error) {
      if (isApiError(error) && error.status === 401) return null
      throw error
    }
  },
}
