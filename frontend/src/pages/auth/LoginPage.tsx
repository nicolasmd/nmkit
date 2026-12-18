import { LoginForm } from "@/features/auth"
import { AuthLayout } from "@/layouts/auth/AuthLayout"

export function LoginPage() {
  return (
    <AuthLayout>
      <LoginForm />
    </AuthLayout>
  )
}
