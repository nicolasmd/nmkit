import { LayoutHeader } from "@/shared/components/layout-header"

export function PlatformHeader() {
  return (
    <LayoutHeader>
      <span className="ml-auto rounded-md border px-2 py-0.5 text-xs font-medium text-muted-foreground">
        Platform administration
      </span>
    </LayoutHeader>
  )
}
