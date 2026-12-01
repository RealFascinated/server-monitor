import { useLayoutEffect, useRef } from "react"
import type { ReactNode } from "react"
import type { LucideIcon } from "lucide-react"

import { Breadcrumb } from "@/components/breadcrumb"
import type { BreadcrumbItem } from "@/components/breadcrumb"
import { cn } from "@/lib/utils"

type PageHeaderProps = {
  /** Only for pages nested below a sidebar destination; top-level pages omit it. */
  breadcrumb?: BreadcrumbItem[]
  icon?: LucideIcon
  title: string
  titleAddon?: ReactNode
  subtitle?: ReactNode
  actions?: ReactNode
  footer?: ReactNode
  sticky?: boolean
  className?: string
}

/**
 * The single page header used by every authenticated page: optional
 * breadcrumb, icon + title, optional subtitle, right-aligned actions (below
 * the title on mobile) and an optional footer such as a tab bar. There is
 * deliberately no divider underneath it.
 */
function PageHeader({
  breadcrumb,
  icon: Icon,
  title,
  titleAddon,
  subtitle,
  actions,
  footer,
  sticky = false,
  className,
}: PageHeaderProps) {
  const headerRef = useRef<HTMLDivElement>(null)

  useLayoutEffect(() => {
    if (!sticky) return

    const el = headerRef.current
    if (!el) return
    const header: HTMLElement = el

    const section = el.closest("section")
    if (!section) return
    const target: HTMLElement = section

    const media = window.matchMedia("(min-width: 1024px)")

    function syncOffset() {
      if (media.matches) {
        target.style.setProperty(
          "--metrics-header-offset",
          `${header.getBoundingClientRect().height}px`
        )
      } else {
        target.style.removeProperty("--metrics-header-offset")
      }
    }

    syncOffset()
    const observer = new ResizeObserver(syncOffset)
    observer.observe(header)
    media.addEventListener("change", syncOffset)
    return () => {
      observer.disconnect()
      media.removeEventListener("change", syncOffset)
      target.style.removeProperty("--metrics-header-offset")
    }
  }, [sticky])

  return (
    <div
      ref={headerRef}
      className={cn(
        "flex flex-col gap-2 pt-3 sm:pt-4",
        sticky
          ? "z-30 bg-background/95 pb-3 backdrop-blur-sm lg:sticky lg:top-0"
          : "mb-4",
        className
      )}
    >
      {breadcrumb ? <Breadcrumb items={breadcrumb} /> : null}

      <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
        <div className="flex min-w-0 flex-1 flex-col gap-1">
          <div className="flex min-w-0 flex-wrap items-center gap-2">
            {Icon ? <Icon className="size-4 shrink-0 text-brand" /> : null}
            <h1>{title}</h1>
            {titleAddon}
          </div>

          {subtitle}
        </div>

        {actions ? (
          <div className="flex shrink-0 flex-wrap items-center gap-2">
            {actions}
          </div>
        ) : null}
      </div>

      {footer}
    </div>
  )
}

export { PageHeader }
