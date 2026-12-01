import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

type SettingsPageContentProps = {
  children: ReactNode
  className?: string
}

function SettingsPageContent({
  children,
  className,
}: SettingsPageContentProps) {
  return (
    <div
      className={cn(
        "flex max-w-3xl flex-col gap-8 [&>section]:mb-0",
        className
      )}
    >
      {children}
    </div>
  )
}

export { SettingsPageContent }
