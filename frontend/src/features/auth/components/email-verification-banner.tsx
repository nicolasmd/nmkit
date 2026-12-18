import { MailWarningIcon } from "lucide-react"

import { Banner } from "@/shared/components/banner"
import { Button } from "@/shared/ui/button"

import { useMe, useResendEmailVerification } from "../api/auth.queries"

/** Reminds a user whose email address is not verified yet, with a resend button. */
export function EmailVerificationBanner() {
  const { data: user } = useMe()
  const resend = useResendEmailVerification()

  if (!user || user.emailVerified) return null

  return (
    <Banner icon={<MailWarningIcon />}>
      <span>Your email address is not verified yet. Check your inbox for the link.</span>
      <Button
        size="sm"
        variant="outline"
        className="ml-auto"
        onClick={() => resend.mutate()}
        disabled={resend.isPending || resend.isSuccess}
      >
        {resend.isSuccess ? "Link sent" : "Resend"}
      </Button>
    </Banner>
  )
}
