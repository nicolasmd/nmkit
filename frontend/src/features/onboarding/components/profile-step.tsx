import { useState } from "react"

import { type CurrentUser, useUpdateEmailPreferences, useUpdateProfile } from "@/features/auth"
import { formErrors, toMessages } from "@/shared/lib/form"

import { Button } from "@/shared/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/shared/ui/card"
import {
  Field,
  FieldContent,
  FieldDescription,
  FieldError,
  FieldGroup,
  FieldLabel,
} from "@/shared/ui/field"
import { Input } from "@/shared/ui/input"
import { Switch } from "@/shared/ui/switch"

/** Confirms the name given at signup and the choice of product emails. */
export function ProfileStep({ user, onDone }: { user: CurrentUser; onDone: () => void }) {
  const updateProfile = useUpdateProfile()
  const updatePreferences = useUpdateEmailPreferences()

  const [firstName, setFirstName] = useState(user.firstName ?? "")
  const [lastName, setLastName] = useState(user.lastName ?? "")
  const [marketingEmails, setMarketingEmails] = useState(user.marketingEmails ?? true)

  const errors = formErrors(updateProfile.error ?? updatePreferences.error)
  const isPending = updateProfile.isPending || updatePreferences.isPending

  async function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    updateProfile.reset()
    updatePreferences.reset()

    try {
      if (firstName !== user.firstName || lastName !== user.lastName) {
        await updateProfile.mutateAsync({ firstName, lastName })
      }
      if (marketingEmails !== user.marketingEmails) {
        await updatePreferences.mutateAsync(marketingEmails)
      }
      onDone()
    } catch {
      // Shown from the mutation state.
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Your profile</CardTitle>
        <CardDescription>Check how your name appears to your teammates.</CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit}>
          <FieldGroup>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field data-invalid={!!errors.fields.firstName}>
                <FieldLabel htmlFor="firstName">First name</FieldLabel>
                <Input
                  id="firstName"
                  value={firstName}
                  onChange={(event) => setFirstName(event.target.value)}
                  autoComplete="given-name"
                  required
                />
                <FieldError errors={toMessages(errors.fields.firstName)} />
              </Field>
              <Field data-invalid={!!errors.fields.lastName}>
                <FieldLabel htmlFor="lastName">Last name</FieldLabel>
                <Input
                  id="lastName"
                  value={lastName}
                  onChange={(event) => setLastName(event.target.value)}
                  autoComplete="family-name"
                  required
                />
                <FieldError errors={toMessages(errors.fields.lastName)} />
              </Field>
            </div>
            <Field orientation="horizontal">
              <FieldContent>
                <FieldLabel htmlFor="marketingEmails">Product emails</FieldLabel>
                <FieldDescription>
                  Tips to get started and news about the platform. Account emails are always sent.
                </FieldDescription>
              </FieldContent>
              <Switch
                id="marketingEmails"
                checked={marketingEmails}
                onCheckedChange={setMarketingEmails}
              />
            </Field>
            <Field>
              {errors.form && <FieldError>{errors.form}</FieldError>}
              <Button type="submit" disabled={isPending}>
                {isPending ? "Saving…" : "Continue"}
              </Button>
            </Field>
          </FieldGroup>
        </form>
      </CardContent>
    </Card>
  )
}
