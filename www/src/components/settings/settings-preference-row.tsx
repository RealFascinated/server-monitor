import type { ReactNode } from "react"

import { cn } from "@/lib/utils"

type SettingsPreferenceRowProps = {
  label: string
  control: ReactNode
  className?: string
}

function SettingsPreferenceRow({
  label,
  control,
  className,
}: SettingsPreferenceRowProps) {
  return (
    <div
      className={cn(
        "flex flex-col gap-3 px-4 py-3.5 sm:flex-row sm:items-center sm:justify-between sm:gap-8",
        className
      )}
    >
      <p className="min-w-0 text-sm font-medium">{label}</p>

      <div className="shrink-0">{control}</div>
    </div>
  )
}

export { SettingsPreferenceRow }
