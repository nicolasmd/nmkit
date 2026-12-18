import { useState } from "react"
import { Link, useSearchParams } from "react-router"

import { useLogout, useMe } from "@/features/auth"
import {
  NEW_ORGANIZATION_PARAM,
  OrganizationStep,
  ProfileStep,
  StepIndicator,
  VerifyEmailStep,
} from "@/features/onboarding"
import { useMyOrganizations } from "@/features/organizations"
import { AuthLayout } from "@/layouts/auth/AuthLayout"
import { Button } from "@/shared/ui/button"

/**
 * Profile → email verification (skipped when already verified) → organization.
 * The step after the profile follows from the data: an unverified user cannot
 * create an organization (the backend answers 403), so they verify first.
 */
export function OnboardingPage() {
  const [searchParams] = useSearchParams()
  const { data: user } = useMe()
  const { data: organizations = [] } = useMyOrganizations()
  const logout = useLogout()

  // Adding another organization from the app skips the profile step.
  const [profileDone, setProfileDone] = useState(searchParams.has(NEW_ORGANIZATION_PARAM))

  if (!user) return null

  const verified = !!user.emailVerified
  const current = !profileDone ? "profile" : verified ? "organization" : "verify"
  const steps = [
    { id: "profile", label: "Profile", done: profileDone },
    { id: "verify", label: "Verify email", done: verified },
    { id: "organization", label: "Organization", done: false },
  ]

  return (
    <AuthLayout className="max-w-md">
      <StepIndicator steps={steps} current={current} />

      {current === "profile" && <ProfileStep user={user} onDone={() => setProfileDone(true)} />}
      {current === "verify" && <VerifyEmailStep user={user} />}
      {current === "organization" && <OrganizationStep />}

      <p className="text-center text-xs text-muted-foreground">
        Signed in as {user.email}.{" "}
        {organizations.length > 0 ? (
          <Link to="/app" className="underline underline-offset-4">
            Back to the dashboard
          </Link>
        ) : (
          <Button
            variant="link"
            className="h-auto p-0 text-xs"
            onClick={() => logout.mutate()}
            disabled={logout.isPending}
          >
            Log out
          </Button>
        )}
      </p>
    </AuthLayout>
  )
}
