// Public API of the auth feature: the session user, account mutations and session guards.
export type {
  CurrentUser,
  LoginRequest,
  RegisterRequest,
  UpdateProfileRequest,
} from "./api/auth.api"
export {
  authKeys,
  bindSessionToApiClient,
  meQuery,
  useLogin,
  useLogout,
  useMe,
  useRegister,
  useResendEmailVerification,
  useUpdateEmailPreferences,
  useUpdateProfile,
  useVerifyEmail,
} from "./api/auth.queries"
export { EmailVerificationBanner } from "./components/email-verification-banner"
export { LoginForm } from "./components/login-form"
export { SessionBoundary } from "./components/session-boundary"
export { SignupForm } from "./components/signup-form"
export { UserMenu } from "./components/user-menu"
export { loadSessionUser, redirectIfAuthenticated, requireSession } from "./guards"
