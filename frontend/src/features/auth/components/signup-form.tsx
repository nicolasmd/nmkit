import { useState } from "react"
import { Link, useNavigate } from "react-router"

import { fieldErrorsByName, isApiError } from "@/shared/api/errors"
import { useRegister } from "../api/auth.queries"
import { cn } from "@/shared/lib/utils"

import { Button } from "@/shared/ui/button"
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/ui/card"
import {
  Field,
  FieldDescription,
  FieldError,
  FieldGroup,
  FieldLabel,
} from "@/shared/ui/field"
import { Input } from "@/shared/ui/input"

/** Same rule as the backend (CreateUserRequest: @Size(min = 12)). */
const PASSWORD_MIN_LENGTH = 12

export function SignupForm({
  className,
  ...props
}: React.ComponentProps<"div">) {
  const navigate = useNavigate()
  const register = useRegister()

  const [email, setEmail] = useState("")
  const [firstName, setFirstName] = useState("")
  const [lastName, setLastName] = useState("")
  const [password, setPassword] = useState("")

  const fieldErrors = fieldErrorsByName(register.error)
  // An already used email (409) belongs next to the email field.
  if (isApiError(register.error) && register.error.status === 409) {
    fieldErrors.email = [register.error.detail ?? register.error.title]
  }
  // Field errors are shown next to their input; any other error above the submit button.
  const formError =
    register.error && Object.keys(fieldErrors).length === 0
      ? isApiError(register.error)
        ? (register.error.detail ?? register.error.title)
        : "Something went wrong. Please try again."
      : undefined

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()

    register.mutate(
      { email, firstName, lastName, password },
      {
        onSuccess: ({ loggedIn }) => navigate(loggedIn ? "/" : "/login", { replace: true }),
      },
    )
  }

  return (
    <div className={cn("flex flex-col gap-6", className)} {...props}>
      <Card>
        <CardHeader className="text-center">
          <CardTitle className="text-xl">Create your account</CardTitle>
          <CardDescription>Enter your details to get started</CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit} noValidate>
            <FieldGroup>
              <Field data-invalid={!!fieldErrors.email}>
                <FieldLabel htmlFor="email">Email</FieldLabel>
                <Input
                  id="email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  placeholder="m@example.com"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  aria-invalid={!!fieldErrors.email}
                  required
                />
                <FieldError errors={toMessages(fieldErrors.email)} />
              </Field>
              <div className="grid gap-6 sm:grid-cols-2">
                <Field data-invalid={!!fieldErrors.firstName}>
                  <FieldLabel htmlFor="firstName">First name</FieldLabel>
                  <Input
                    id="firstName"
                    name="firstName"
                    autoComplete="given-name"
                    value={firstName}
                    onChange={(event) => setFirstName(event.target.value)}
                    aria-invalid={!!fieldErrors.firstName}
                    required
                  />
                  <FieldError errors={toMessages(fieldErrors.firstName)} />
                </Field>
                <Field data-invalid={!!fieldErrors.lastName}>
                  <FieldLabel htmlFor="lastName">Last name</FieldLabel>
                  <Input
                    id="lastName"
                    name="lastName"
                    autoComplete="family-name"
                    value={lastName}
                    onChange={(event) => setLastName(event.target.value)}
                    aria-invalid={!!fieldErrors.lastName}
                    required
                  />
                  <FieldError errors={toMessages(fieldErrors.lastName)} />
                </Field>
              </div>
              <Field data-invalid={!!fieldErrors.password}>
                <FieldLabel htmlFor="password">Password</FieldLabel>
                <Input
                  id="password"
                  name="password"
                  type="password"
                  autoComplete="new-password"
                  minLength={PASSWORD_MIN_LENGTH}
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  aria-invalid={!!fieldErrors.password}
                  required
                />
                {fieldErrors.password ? (
                  <FieldError errors={toMessages(fieldErrors.password)} />
                ) : (
                  <FieldDescription>
                    At least {PASSWORD_MIN_LENGTH} characters.
                  </FieldDescription>
                )}
              </Field>
              <Field>
                {formError && <FieldError>{formError}</FieldError>}
                <Button type="submit" disabled={register.isPending}>
                  {register.isPending ? "Creating account…" : "Create account"}
                </Button>
                <FieldDescription className="text-center">
                  Already have an account? <Link to="/login">Log in</Link>
                </FieldDescription>
              </Field>
            </FieldGroup>
          </form>
        </CardContent>
      </Card>
      <FieldDescription className="px-6 text-center">
        By creating an account, you agree to our <a href="#">Terms of Service</a>{" "}
        and <a href="#">Privacy Policy</a>.
      </FieldDescription>
    </div>
  )
}

function toMessages(messages: string[] | undefined) {
  return messages?.map((message) => ({ message }))
}
