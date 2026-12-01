import { Link } from "@tanstack/react-router"
import type { LinkProps } from "@tanstack/react-router"
import type { LucideIcon } from "lucide-react"
import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

/** Underline tab style shared by every tab bar in the app. */
const pageTabClassName =
  "-mb-px flex min-w-0 flex-1 shrink-0 items-center justify-center gap-1.5 border-b-2 border-transparent px-3 py-2 text-sm font-medium whitespace-nowrap text-muted-foreground transition-colors hover:text-foreground focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none sm:flex-none [&.active]:border-primary [&.active]:text-foreground"

/** Active-state variant of the tab style for non-link (button) tabs. */
const pageTabActiveClassName = "border-primary text-foreground"

type PageTabsProps = {
  label: string
  children: ReactNode
  className?: string
}

/** Horizontal underline tab bar; place it in a `PageHeader` footer. */
function PageTabs({ label, children, className }: PageTabsProps) {
  return (
    <nav
      aria-label={label}
      className={cn(
        "-mb-3 flex overflow-x-auto overflow-y-hidden border-b border-border sm:-mb-4",
        className
      )}
    >
      {children}
    </nav>
  )
}

type PageTabLinkProps = LinkProps & {
  icon?: LucideIcon
  children: ReactNode
}

/** A router-link tab, active when its route matches. */
function PageTabLink({ icon: Icon, children, ...linkProps }: PageTabLinkProps) {
  return (
    <Link {...linkProps} className={pageTabClassName}>
      {Icon ? <Icon aria-hidden className="hidden size-3.5 sm:block" /> : null}
      {children}
    </Link>
  )
}

export { PageTabLink, PageTabs, pageTabActiveClassName, pageTabClassName }
