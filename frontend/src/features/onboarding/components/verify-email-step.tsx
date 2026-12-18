import { MailIcon } from "lucide-react"
import { useState } from "react"

import { type CurrentUser, useMe, useResendEmailVerification } from "@/features/auth"
import { formErrors } from "@/shared/lib/form"

import { Button } from "@/shared/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/shared/ui/card"
import { Field, FieldDescription, FieldError, FieldGroup } from "@/shared/ui/field"

/**
 * Creating an organization needs a verified email. The link opens /verify-email,
 * often in another tab: coming back here refetches the user, and the step moves on.
 */
export function VerifyEmailStep({ user }: { user: CurrentUser }) {
  const me = useMe()
  const resend = useResendEmailVerification()
  const errors = formErrors(resend.error)
  const [checked, setChecked] = useState(false)

  function check() {
    setChecked(true)
    me.refetch()
  }

  return (
    <Card>
      <CardHeader>
        <div className="mb-2 flex size-10 items-center justify-center bg-muted">
          <MailIcon className="size-5" />
        </div>
        <CardTitle>Verify your email</CardTitle>
        <CardDescription>
          We sent a link to <span className="font-medium text-foreground">{user.email}</span>.
          Open it to confirm your address, then come back here.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <FieldGroup>
          <Field>
            <Button onClick={check} disabled={me.isFetching}>
              {me.isFetching ? "Checking…" : "I've verified my email"}
            </Button>
            {checked && !me.isFetching && !user.emailVerified && (
              <FieldDescription className="text-center">
                Not verified yet. Check your inbox and spam folder.
              </FieldDescription>
            )}
          </Field>
          <Field>
            {errors.form && <FieldError>{errors.form}</FieldError>}
            <Button
              variant="outline"
              onClick={() => resend.mutate()}
              disabled={resend.isPending || resend.isSuccess}
            >
              {resend.isSuccess ? "Link sent" : resend.isPending ? "Sending…" : "Resend the link"}
            </Button>
          </Field>
        </FieldGroup>
      </CardContent>
    </Card>
  )
}
