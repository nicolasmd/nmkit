import { Link, useNavigate } from "react-router"
import { useState } from "react"

import { fieldErrorsByName, isApiError } from "@/shared/api/errors"
import { useLogin } from "../api/auth.queries"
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

export function LoginForm({
  className,
  ...props
}: React.ComponentProps<"div">) {
  const navigate = useNavigate()
  const login = useLogin()

  const [email, setEmail] = useState("")
  const [password, setPassword] = useState("")

  const fieldErrors = fieldErrorsByName(login.error)
  // Field errors are shown next to their input; any other error above the submit button.
  const formError =
    login.error && Object.keys(fieldErrors).length === 0
      ? isApiError(login.error)
        ? (login.error.detail ?? login.error.title)
        : "Something went wrong. Please try again."
      : undefined

  function handleSubmit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault()

    login.mutate(
      { email, password },
      { onSuccess: () => navigate("/", { replace: true }) },
    )
  }

  return (
    <div className={cn("flex flex-col gap-6", className)} {...props}>
      <Card>
        <CardHeader className="text-center">
          <CardTitle className="text-xl">Welcome back</CardTitle>
          <CardDescription>
            Login with your email and password
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit}>
            <FieldGroup>
              <Field data-invalid={!!fieldErrors.email}>
                <FieldLabel htmlFor="email">Email</FieldLabel>
                <Input
                  id="email"
                  name="email"
                  type="email"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  autoComplete="email"
                  required
                />
                <FieldError errors={toMessages(fieldErrors.email)} />
              </Field>
              <Field data-invalid={!!fieldErrors.password}>
                <div className="flex items-center">
                  <FieldLabel htmlFor="password">Password</FieldLabel>
                  <a
                    href="#"
                    className="ml-auto text-sm underline-offset-4 hover:underline"
                  >
                    Forgot your password?
                  </a>
                </div>
                <Input
                  id="password"
                  name="password"
                  type="password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  autoComplete="current-password"
                  required
                />
                <FieldError errors={toMessages(fieldErrors.password)} />
              </Field>
              <Field>
                {formError && <FieldError>{formError}</FieldError>}
                <Button type="submit" disabled={login.isPending}>
                  {login.isPending ? "Logging in…" : "Login"}
                </Button>
                <FieldDescription className="text-center">
                  Don&apos;t have an account? <Link to="/signup">Sign up</Link>
                </FieldDescription>
              </Field>
            </FieldGroup>
          </form>
        </CardContent>
      </Card>
      <FieldDescription className="px-6 text-center">
        By clicking continue, you agree to our <a href="#">Terms of Service</a>{" "}
        and <a href="#">Privacy Policy</a>.
      </FieldDescription>
    </div>
  )
}

function toMessages(messages: string[] | undefined) {
  return messages?.map((message) => ({ message }))
}
