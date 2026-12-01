import type { AlertSeverity } from "@/lib/api/user/alerts"
import { SEVERITY_LABELS } from "@/lib/alerts/summary"
import { cn } from "@/lib/utils"

/** Solid-fill severity chip; the fills are chosen so the label stays readable in both themes. */
function AlertSeverityBadge({ severity }: { severity: AlertSeverity }) {
  return (
    <span
      className={cn(
        "shrink-0 rounded-full px-2 py-0.5 text-[11px] font-semibold",
        severity === "CRITICAL"
          ? "bg-red-600 text-white"
          : "bg-amber-400 text-neutral-900"
      )}
    >
      {SEVERITY_LABELS[severity]}
    </span>
  )
}

export { AlertSeverityBadge }
