import { appConfig } from "@/shared/config/app-config"
import { cn } from "@/shared/lib/utils"

/** The product logo and name, from the app config. */
export function BrandMark({ className }: { className?: string }) {
  const Logo = appConfig.logo

  return (
    <div className={cn("flex items-center gap-2 font-medium", className)}>
      <div className="flex size-6 items-center justify-center rounded-md bg-primary text-primary-foreground">
        <Logo className="size-4" />
      </div>
      {appConfig.productName}
    </div>
  )
}
