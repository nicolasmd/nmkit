import { useState } from "react"
import { useNavigate } from "react-router"

import { organizationPath, useCreateOrganization } from "@/features/organizations"
import { formErrors, toMessages } from "@/shared/lib/form"

import { Button } from "@/shared/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/shared/ui/card"
import { Field, FieldDescription, FieldError, FieldGroup, FieldLabel } from "@/shared/ui/field"
import { Input } from "@/shared/ui/input"

/** Creates an organization (the user becomes its admin) and opens it in the dashboard. */
export function OrganizationStep() {
  const navigate = useNavigate()
  const create = useCreateOrganization()
  const [name, setName] = useState("")
  const errors = formErrors(create.error)

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()
    create.mutate(
      { name },
      {
        onSuccess: (organization) => {
          navigate(organization.id ? organizationPath(organization.id) : "/app", { replace: true })
        },
      },
    )
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Create your organization</CardTitle>
        <CardDescription>
          An organization holds your team and its work. You can invite members once it is created.
        </CardDescription>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit}>
          <FieldGroup>
            <Field data-invalid={!!errors.fields.name}>
              <FieldLabel htmlFor="organizationName">Organization name</FieldLabel>
              <Input
                id="organizationName"
                value={name}
                onChange={(event) => setName(event.target.value)}
                placeholder="Acme"
                autoComplete="organization"
                required
              />
              <FieldError errors={toMessages(errors.fields.name)} />
            </Field>
            <Field>
              {errors.form && <FieldError>{errors.form}</FieldError>}
              <Button type="submit" disabled={create.isPending}>
                {create.isPending ? "Creating…" : "Create organization"}
              </Button>
              <FieldDescription className="text-center">
                Joining an existing team? Ask an admin for an invitation.
              </FieldDescription>
            </Field>
          </FieldGroup>
        </form>
      </CardContent>
    </Card>
  )
}
