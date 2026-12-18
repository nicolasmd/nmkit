import { redirect, type RouteObject } from "react-router"

import { redirectIfAuthenticated, requireSession, SessionBoundary } from "@/features/auth"
import { redirectIfOnboarded } from "@/features/onboarding"
import { LoginPage } from "@/pages/auth/LoginPage"
import { OnboardingPage } from "@/pages/auth/OnboardingPage"
import { SignupPage } from "@/pages/auth/SignupPage"
import { VerifyEmailPage } from "@/pages/auth/VerifyEmailPage"

import { platformRoutes } from "./platform.routes"
import { workspaceRoutes } from "./workspace.routes"

/**
 * Every route of the app. The two spaces are separate branches, each with its own
 * layout and guard: the workspace (/app) and the platform administration (/platform).
 */
export const routes: RouteObject[] = [
  { path: "/login", loader: redirectIfAuthenticated, element: <LoginPage /> },
  { path: "/signup", loader: redirectIfAuthenticated, element: <SignupPage /> },
  // Opened from the email link, with or without a session.
  { path: "/verify-email", element: <VerifyEmailPage /> },
  {
    // Every route below requires a session.
    loader: requireSession,
    element: <SessionBoundary />,
    children: [
      { path: "/onboarding", loader: redirectIfOnboarded, element: <OnboardingPage /> },
      ...workspaceRoutes,
      ...platformRoutes,
    ],
  },
  { path: "/", loader: () => redirect("/app") },
  // Unknown paths, including the pre-/app URLs (/members, /settings), go home.
  { path: "*", loader: () => redirect("/") },
]
