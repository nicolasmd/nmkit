import { SignupForm } from "@/features/auth"
import { AuthLayout } from "@/layouts/auth/AuthLayout"

export function SignupPage() {
  return (
    <AuthLayout>
      <SignupForm />
    </AuthLayout>
  )
}
