import type { ReactNode } from "react"

import { SectionHeading } from "@/components/section-heading"
import { cn } from "@/lib/utils"

type AccountSectionProps = {
  id: string
  title: string
  children: ReactNode
}

/**
 * A top-level section of the account page. It is the scroll target of the
 * settings nav, so it reserves room for the sticky page header.
 */
function AccountSection({ id, title, children }: AccountSectionProps) {
  return (
    <section
      id={id}
      className="mb-0 flex scroll-mt-[calc(var(--metrics-header-offset,0px)+1.5rem)] flex-col gap-3"
    >
      <SectionHeading title={title} />
      {children}
    </section>
  )
}

type AccountCardProps = {
  title?: string
  description?: string
  action?: ReactNode
  children: ReactNode
  className?: string
}

/** A bordered card with an optional titled header inside an account section. */
function AccountCard({
  title,
  description,
  action,
  children,
  className,
}: AccountCardProps) {
  return (
    <div
      className={cn(
        "flex flex-col overflow-hidden rounded-lg border border-border bg-card",
        className
      )}
    >
      {title ? (
        <div className="flex items-start justify-between gap-4 border-b border-border px-4 py-3">
          <div className="flex min-w-0 flex-col gap-0.5">
            <h3 className="text-sm font-semibold text-foreground">{title}</h3>
            {description ? (
              <p className="text-xs text-muted-foreground">{description}</p>
            ) : null}
          </div>
          {action ? <div className="shrink-0">{action}</div> : null}
        </div>
      ) : null}
      {children}
    </div>
  )
}

export { AccountCard, AccountSection }
