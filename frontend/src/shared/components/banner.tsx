import type { ReactNode } from "react"

/** A full-width notice strip, shown under a layout header. */
export function Banner({ icon, children }: { icon: ReactNode; children: ReactNode }) {
  return (
    <div className="flex flex-wrap items-center gap-3 border-b bg-muted/60 px-4 py-2 text-sm [&>svg]:size-4 [&>svg]:shrink-0 [&>svg]:text-muted-foreground">
      {icon}
      {children}
    </div>
  )
}
