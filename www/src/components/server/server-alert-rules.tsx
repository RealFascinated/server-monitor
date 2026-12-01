import { Link } from "@tanstack/react-router"
import { ChevronRight } from "lucide-react"
import { useState } from "react"

import { AlertSeverityBadge } from "@/components/alerts/alert-severity-badge"
import { SimpleTooltip } from "@/components/simple-tooltip"
import { useTemperatureUnit } from "@/hooks/use-temperature-unit"
import { describeCondition, describeLabelFilter } from "@/lib/alerts/summary"
import type { AlertEvent, AlertRule } from "@/lib/api/user/alerts"
import { formatDateWithRelative, formatRelativeTime } from "@/lib/formatter"
import { cn } from "@/lib/utils"

type ServerAlertRulesProps = {
  rules: AlertRule[]
  /** Unresolved events of this server, one per rule and label set. */
  ownFiring: AlertEvent[]
  /** Unresolved events of every server in the account, used to name the other servers. */
  allFiring: AlertEvent[]
  serverId: number
}

function ruleTitle(rule: AlertRule): string {
  return rule.name || rule.metricLabel
}

function RuleRow({
  rule,
  ownEvents,
  otherServerNames,
  otherCount,
}: {
  rule: AlertRule
  ownEvents: AlertEvent[]
  otherServerNames: string[]
  otherCount: number
}) {
  const { temperatureUnit } = useTemperatureUnit()
  const filter = describeLabelFilter(rule.labelFilter)
  const firingSince = ownEvents.reduce<string | null>(
    (earliest, event) =>
      earliest == null || event.startedAt < earliest
        ? event.startedAt
        : earliest,
    null
  )

  const othersText = (
    <span className="tooltip-hint text-xs text-muted-foreground">
      Firing on {otherCount} other {otherCount === 1 ? "server" : "servers"}
    </span>
  )

  return (
    <li className="flex flex-col gap-2 px-4 py-3 sm:flex-row sm:items-center sm:justify-between sm:gap-4">
      <div className="flex min-w-0 flex-col gap-0.5">
        <div className="flex flex-wrap items-center gap-2">
          <Link
            to="/alerts/groups/$groupId/rules/$ruleId"
            params={{ groupId: String(rule.groupId), ruleId: String(rule.id) }}
            className="truncate font-medium text-foreground hover:text-brand"
          >
            {ruleTitle(rule)}
          </Link>
          <AlertSeverityBadge severity={rule.severity} />
        </div>
        <span className="text-sm text-muted-foreground">
          {describeCondition(
            {
              metricLabel: rule.metricLabel,
              unit: rule.unit,
              operator: rule.operator,
              threshold: rule.threshold,
              windowSeconds: rule.windowSeconds,
            },
            temperatureUnit
          )}
          {" · "}
          {rule.groupName}
        </span>
        {filter ? (
          <span className="truncate font-mono text-xs text-muted-foreground">
            {filter}
          </span>
        ) : null}
      </div>
      <div className="flex shrink-0 flex-col gap-0.5 sm:items-end">
        {!rule.enabled ? (
          <span className="text-sm text-muted-foreground">Disabled</span>
        ) : firingSince ? (
          <SimpleTooltip content={formatDateWithRelative(firingSince)}>
            <span className="inline-flex w-fit rounded-sm bg-red-100 px-2 py-0.5 text-xs font-medium text-red-800 dark:bg-red-900/40 dark:text-red-300">
              Firing since {formatRelativeTime(firingSince)}
            </span>
          </SimpleTooltip>
        ) : (
          <span className="inline-flex w-fit rounded-sm bg-green-100 px-2 py-0.5 text-xs font-medium text-green-800 dark:bg-green-900/40 dark:text-green-300">
            OK
          </span>
        )}
        {rule.enabled && otherCount > 0 ? (
          otherServerNames.length > 0 ? (
            <SimpleTooltip content={otherServerNames.join(", ")}>
              {othersText}
            </SimpleTooltip>
          ) : (
            othersText
          )
        ) : null}
      </div>
    </li>
  )
}

/**
 * The rules a server inherits with this server's own state for each: firing rules first, healthy
 * ones collapsed. The rule's own firing count spans the whole group, so the state comes from the
 * server's events and the group-wide count is only shown as a secondary hint.
 */
function ServerAlertRules({
  rules,
  ownFiring,
  allFiring,
  serverId,
}: ServerAlertRulesProps) {
  const [showOk, setShowOk] = useState(false)

  const rows = rules.map((rule) => {
    const ownEvents = ownFiring.filter((event) => event.ruleId === rule.id)
    const otherServerNames = [
      ...new Set(
        allFiring
          .filter(
            (event) => event.ruleId === rule.id && event.serverId !== serverId
          )
          .map((event) => event.serverName ?? `Server ${event.serverId}`)
      ),
    ]
    const otherCount = Math.max(
      otherServerNames.length,
      rule.firingCount - (ownEvents.length > 0 ? 1 : 0)
    )
    return { rule, ownEvents, otherServerNames, otherCount }
  })

  const firingRows = rows.filter((row) => row.ownEvents.length > 0)
  const quietRows = rows.filter((row) => row.ownEvents.length === 0)
  const quietLabel = `${quietRows.length} OK ${quietRows.length === 1 ? "rule" : "rules"}`

  return (
    <div className="flex flex-col gap-3">
      {firingRows.length > 0 ? (
        <ul className="divide-y divide-border rounded-lg border border-border bg-card">
          {firingRows.map((row) => (
            <RuleRow key={row.rule.id} {...row} />
          ))}
        </ul>
      ) : (
        <p className="text-sm text-muted-foreground">
          Nothing is firing for this server.
        </p>
      )}
      {quietRows.length > 0 ? (
        <div className="flex flex-col gap-3">
          <button
            type="button"
            aria-expanded={showOk}
            onClick={() => setShowOk((current) => !current)}
            className="flex w-fit items-center gap-1.5 text-sm font-medium text-muted-foreground hover:text-foreground"
          >
            <ChevronRight
              aria-hidden
              className={cn(
                "size-4 transition-transform",
                showOk && "rotate-90"
              )}
            />
            {quietLabel}
          </button>
          {showOk ? (
            <ul className="divide-y divide-border rounded-lg border border-border bg-card">
              {quietRows.map((row) => (
                <RuleRow key={row.rule.id} {...row} />
              ))}
            </ul>
          ) : null}
        </div>
      ) : null}
    </div>
  )
}

export { ServerAlertRules }
