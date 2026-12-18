import type { ReactNode } from "react"

import { BrandMark } from "@/shared/components/brand-mark"
import { cn } from "@/shared/lib/utils"

/** Centered column with the product mark, for pages outside the two spaces (login, signup, onboarding). */
export function AuthLayout({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <div className="flex min-h-svh flex-col items-center justify-center gap-6 bg-muted p-6 md:p-10">
      <div className={cn("flex w-full max-w-sm flex-col gap-6", className)}>
        <BrandMark className="self-center" />
        {children}
      </div>
    </div>
  )
}
