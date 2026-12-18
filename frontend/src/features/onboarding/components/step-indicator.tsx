import { CheckIcon } from "lucide-react"

import { cn } from "@/shared/lib/utils"

export interface Step {
  id: string
  label: string
  done: boolean
}

/** Numbered steps; the current one is highlighted, finished ones get a check. */
export function StepIndicator({ steps, current }: { steps: Step[]; current: string }) {
  return (
    <ol className="flex items-center gap-2 text-xs">
      {steps.map((step, index) => {
        const isCurrent = step.id === current
        return (
          <li key={step.id} className="flex flex-1 items-center gap-2">
            <span
              aria-current={isCurrent ? "step" : undefined}
              className={cn(
                "flex size-6 shrink-0 items-center justify-center border font-medium",
                isCurrent && "border-primary bg-primary text-primary-foreground",
                !isCurrent && step.done && "border-primary text-primary",
                !isCurrent && !step.done && "text-muted-foreground",
              )}
            >
              {step.done && !isCurrent ? <CheckIcon className="size-3.5" /> : index + 1}
            </span>
            <span className={cn("truncate", isCurrent ? "font-medium" : "text-muted-foreground")}>
              {step.label}
            </span>
            {index < steps.length - 1 && <span className="h-px flex-1 bg-border" />}
          </li>
        )
      })}
    </ol>
  )
}
