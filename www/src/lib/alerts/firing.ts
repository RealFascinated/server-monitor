import type {
  AlertEvent,
  AlertRule,
  AlertSeverity,
} from "@/lib/api/user/alerts"

/** A firing event joined with the rule fields the API doesn't put on the event itself. */
export type FiringAlert = {
  event: AlertEvent
  ruleName: string
  severity: AlertSeverity
  groupId: number | null
  groupName: string | null
}

const SEVERITY_RANK: Record<AlertSeverity, number> = {
  CRITICAL: 0,
  WARNING: 1,
}

/**
 * Joins firing events with their rules and orders them most severe first,
 * then longest-firing first.
 */
export function buildFiringAlerts(
  events: AlertEvent[],
  rules: AlertRule[]
): FiringAlert[] {
  const rulesById = new Map(rules.map((rule) => [rule.id, rule]))

  return events
    .map((event) => {
      const rule = rulesById.get(event.ruleId)

      return {
        event,
        ruleName: event.ruleName || rule?.name || event.metricLabel,
        severity: rule?.severity ?? "WARNING",
        groupId: rule?.groupId ?? null,
        groupName: rule?.groupName ?? null,
      } satisfies FiringAlert
    })
    .sort(
      (first, second) =>
        SEVERITY_RANK[first.severity] - SEVERITY_RANK[second.severity] ||
        new Date(first.event.startedAt).getTime() -
          new Date(second.event.startedAt).getTime()
    )
}
