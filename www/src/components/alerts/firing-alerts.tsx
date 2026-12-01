import { useQuery } from "@tanstack/react-query"
import { Link } from "@tanstack/react-router"
import { CircleCheck } from "lucide-react"
import { useMemo } from "react"

import { SimpleTooltip } from "@/components/simple-tooltip"
import { useAlertRules } from "@/hooks/use-alert-rules"
import { useUserServers } from "@/hooks/use-user-servers"
import { buildFiringAlerts } from "@/lib/alerts/firing"
import type { FiringAlert } from "@/lib/alerts/firing"
import { SEVERITY_LABELS } from "@/lib/alerts/summary"
import type { AlertSeverity } from "@/lib/api/user/alerts"
import { alertEventsQueryOptions } from "@/lib/api/user/alerts.queries"
import { formatDateWithRelative, formatRelativeTime } from "@/lib/formatter"
import { cn } from "@/lib/utils"

/** Enough for every firing alert an account realistically has; the page isn't paginated. */
const FIRING_PAGE = { page: 1, count: 50 }

const ROW_LAYOUT =
  "md:grid md:grid-cols-[minmax(0,1.2fr)_minmax(0,1.5fr)_6rem_8rem_8rem] md:items-center md:gap-4"

function SeverityChip({ severity }: { severity: AlertSeverity }) {
  return (
    <span
      className={cn(
        "inline-flex w-fit shrink-0 rounded-full px-2.5 py-0.5 text-xs font-semibold",
        severity === "CRITICAL"
          ? "bg-error text-white"
          : "bg-warning text-black"
      )}
    >
      {SEVERITY_LABELS[severity]}
    </span>
  )
}

function FiringRow({ alert }: { alert: FiringAlert }) {
  const { event } = alert
  const labels = Object.values(event.labels).join(" · ")

  return (
    <li
      className={cn(
        "flex flex-col gap-2 border-b border-border px-4 py-3 last:border-0",
        ROW_LAYOUT
      )}
    >
      <div className="flex items-center justify-between gap-3 md:contents">
        <Link
          to="/servers/$serverId"
          params={{ serverId: String(event.serverId) }}
          className="min-w-0 truncate font-medium text-foreground hover:text-brand md:order-1"
        >
          {event.serverName ?? `Server ${event.serverId}`}
        </Link>
        <span className="md:order-3">
          <SeverityChip severity={alert.severity} />
        </span>
      </div>
      <div className="flex min-w-0 flex-col md:order-2">
        <span className="truncate text-sm text-foreground">
          {alert.ruleName}
        </span>
        {labels ? (
          <span className="truncate font-mono text-xs text-muted-foreground">
            {labels}
          </span>
        ) : null}
      </div>
      <div className="flex items-center justify-between gap-3 text-sm text-muted-foreground md:contents">
        <SimpleTooltip content={formatDateWithRelative(event.startedAt)}>
          <span className="w-fit tooltip-hint md:order-4">
            <span className="md:hidden">Since </span>
            {formatRelativeTime(event.startedAt)}
          </span>
        </SimpleTooltip>
        {alert.groupId != null ? (
          <Link
            to="/alerts/groups/$groupId"
            params={{ groupId: String(alert.groupId) }}
            className="min-w-0 truncate hover:text-brand md:order-5 md:text-right"
          >
            {alert.groupName ?? "Group"}
          </Link>
        ) : (
          <span className="md:order-5" />
        )}
      </div>
    </li>
  )
}

/** Account-wide list of what is firing right now: which server, which rule, how bad and since when. */
function FiringAlerts() {
  const events = useQuery(
    alertEventsQueryOptions(FIRING_PAGE, { state: "firing" })
  )
  const rules = useAlertRules()
  const servers = useUserServers()

  const alerts = useMemo(
    () => buildFiringAlerts(events.data?.items ?? [], rules.data ?? []),
    [events.data, rules.data]
  )

  if (events.isPending || rules.isPending) {
    return null
  }
  if (events.error) {
    return <p className="text-sm text-error">Could not load firing alerts.</p>
  }

  if (alerts.length === 0) {
    const serverCount = servers.data?.length ?? 0

    return (
      <section className="flex items-center gap-4 rounded-lg border border-success/40 bg-success/10 px-5 py-4">
        <CircleCheck aria-hidden className="size-8 shrink-0 text-success" />
        <div className="flex flex-col gap-0.5">
          <h2 className="font-semibold text-base text-foreground">All clear</h2>
          <p className="text-sm text-muted-foreground">
            No alerts firing across {serverCount}{" "}
            {serverCount === 1 ? "server" : "servers"}
          </p>
        </div>
      </section>
    )
  }

  return (
    <section className="flex flex-col gap-3">
      <h2 className="font-semibold text-base text-foreground">
        Firing now{" "}
        <span className="font-normal text-muted-foreground">
          ({alerts.length})
        </span>
      </h2>
      <div className="overflow-hidden rounded-lg border border-border bg-card">
        <div
          className={cn(
            "hidden border-b border-border bg-muted px-4 py-2 text-xs font-medium text-muted-foreground",
            ROW_LAYOUT
          )}
        >
          <span>Server</span>
          <span>Alert</span>
          <span>Severity</span>
          <span>Since</span>
          <span className="text-right">Group</span>
        </div>
        <ul>
          {alerts.map((alert) => (
            <FiringRow key={alert.event.id} alert={alert} />
          ))}
        </ul>
      </div>
    </section>
  )
}

export { FiringAlerts }
