import { CircleCheckIcon, CircleXIcon, LoaderCircleIcon } from "lucide-react"
import { useEffect, useRef } from "react"
import { Link, useSearchParams } from "react-router"

import { useVerifyEmail } from "@/features/auth"
import { isApiError } from "@/shared/api/errors"

import { Button } from "@/shared/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/shared/ui/card"

/** Landing page of the verification link: `/verify-email?token=…`. Works with or without a session. */
export function VerifyEmailPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get("token")
  const verify = useVerifyEmail()

  // A token is single-use: send it once, even when StrictMode runs effects twice.
  const sentToken = useRef<string | null>(null)
  useEffect(() => {
    if (token && sentToken.current !== token) {
      sentToken.current = token
      verify.mutate(token)
    }
  }, [token, verify])

  const failed = !token || verify.isError
  const message = !token
    ? "This link is incomplete. Open the link from the email again."
    : isApiError(verify.error)
      ? (verify.error.detail ?? verify.error.title)
      : "Something went wrong. Please try again."

  return (
    <div className="flex min-h-svh flex-col items-center justify-center bg-muted p-6 md:p-10">
      <Card className="w-full max-w-sm text-center">
        <CardHeader className="items-center">
          <div className="mx-auto mb-2">
            {verify.isSuccess ? (
              <CircleCheckIcon className="size-8 text-primary" />
            ) : failed ? (
              <CircleXIcon className="size-8 text-destructive" />
            ) : (
              <LoaderCircleIcon className="size-8 animate-spin text-muted-foreground" />
            )}
          </div>
          <CardTitle>
            {verify.isSuccess ? "Email verified" : failed ? "Verification failed" : "Verifying…"}
          </CardTitle>
          <CardDescription>
            {verify.isSuccess ? "Your email address is confirmed. You can continue." : failed ? message : null}
          </CardDescription>
        </CardHeader>
        {(verify.isSuccess || failed) && (
          <CardContent>
            <Button className="w-full" nativeButton={false} render={<Link to="/" />}>
              Continue
            </Button>
          </CardContent>
        )}
      </Card>
    </div>
  )
}
