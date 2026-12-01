import type { LucideIcon } from "lucide-react"
import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

type SectionHeadingProps = {
  title: string
  icon?: LucideIcon
  /** Muted trailing text such as a count. */
  addon?: ReactNode
  action?: ReactNode
  className?: string
}

/**
 * The one heading style for a titled section on any page (Profile, Security,
 * General, Firing now, Authentication, ...), with an optional right-aligned action.
 */
function SectionHeading({
  title,
  icon: Icon,
  addon,
  action,
  className,
}: SectionHeadingProps) {
  return (
    <div className={cn("flex items-center justify-between gap-3", className)}>
      <h2 className="flex min-w-0 items-center gap-2 font-semibold tracking-tight text-base text-foreground">
        {Icon ? (
          <Icon aria-hidden className="size-4 shrink-0 text-brand" />
        ) : null}
        <span className="truncate">{title}</span>
        {addon ? (
          <span className="font-normal text-muted-foreground">{addon}</span>
        ) : null}
      </h2>
      {action}
    </div>
  )
}

export { SectionHeading }
