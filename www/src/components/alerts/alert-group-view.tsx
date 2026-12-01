import { useQuery } from "@tanstack/react-query"
import { Link, useNavigate } from "@tanstack/react-router"
import {
  FolderKanban,
  History,
  Pencil,
  Server,
  Trash2,
  Zap,
} from "lucide-react"

import { AddAlertDialog } from "@/components/alerts/add-alert-dialog"
import { AlertEventsTable } from "@/components/alerts/alert-events-table"
import { AlertRulesTable } from "@/components/alerts/alert-rules-table"
import { GroupDestination } from "@/components/alerts/group-destination"
import { GroupDialog } from "@/components/alerts/group-dialog"
import { GroupEnabledToggle } from "@/components/alerts/group-enabled-toggle"
import { Callout } from "@/components/callout"
import { ConfirmDialog } from "@/components/confirm-dialog"
import { EmptyState } from "@/components/empty-state"
import { MetricStatCard } from "@/components/metrics/metric-stat-card"
import { PageHeader } from "@/components/page-header"
import { QueryStatusShell } from "@/components/query-status-shell"
import { SectionHeading } from "@/components/section-heading"
import { Button } from "@/components/ui/button"
import { authenticatedPageSectionClassName } from "@/lib/layout"
import { useAlertGroup, useDeleteAlertGroup } from "@/hooks/use-alert-groups"
import { useAlertRules } from "@/hooks/use-alert-rules"
import { alertEventsQueryOptions } from "@/lib/api/user/alerts.queries"
import { formatCount } from "@/lib/formatter"
import { attentionCountColorClass } from "@/lib/metrics/percent-level"

const RECENT_EVENT_COUNT = 5

function RecentActivity({ groupId }: { groupId: number }) {
  const { data } = useQuery(
    alertEventsQueryOptions({ page: 1, count: RECENT_EVENT_COUNT }, { groupId })
  )

  return (
    <div className="flex flex-col gap-3">
      <SectionHeading
        icon={History}
        title="Recent activity"
        action={
          <Button asChild variant="ghost" size="sm">
            <Link to="/alerts/history" search={{ groupId }}>
              View all
            </Link>
          </Button>
        }
      />
      {data && data.items.length > 0 ? (
        <AlertEventsTable events={data.items} />
      ) : (
        <p className="text-sm text-muted-foreground">
          Nothing has fired for this group yet.
        </p>
      )}
    </div>
  )
}

function AlertGroupView({ groupId }: { groupId: number }) {
  const navigate = useNavigate()
  const group = useAlertGroup(groupId)
  const rules = useAlertRules(groupId)
  const remove = useDeleteAlertGroup()

  return (
    <section className={authenticatedPageSectionClassName}>
      <QueryStatusShell
        error={group.error ?? rules.error}
        isPending={group.isPending || rules.isPending}
        loadingMessage="Loading group…"
        fallbackMessage="Could not load this alert group."
        fallbackTitle="Group unavailable"
      >
        {group.data ? (
          <>
            <PageHeader
              breadcrumb={[
                { label: "Alerts", to: "/alerts/groups" },
                { label: group.data.name, current: true },
              ]}
              icon={FolderKanban}
              title={group.data.name}
              subtitle={
                <p className="inline-flex flex-wrap items-center gap-1.5 text-sm text-muted-foreground">
                  Notifies <GroupDestination group={group.data} />
                </p>
              }
              actions={
                <>
                  <span className="text-sm text-muted-foreground">
                    {group.data.enabled ? "Enabled" : "Disabled"}
                  </span>
                  <GroupEnabledToggle group={group.data} />
                  <GroupDialog
                    group={group.data}
                    trigger={
                      <Button type="button" variant="outline" size="sm">
                        <Pencil />
                        Edit group
                      </Button>
                    }
                  />

                  {group.data.defaultGroup ? null : (
                    <ConfirmDialog
                      trigger={
                        <Button type="button" variant="destructive" size="sm">
                          <Trash2 />
                          Delete
                        </Button>
                      }
                      title={`Delete ${group.data.name}?`}
                      description="This deletes the group and all of its alerts. The servers themselves are not affected."
                      confirmLabel="Delete"
                      confirmVariant="destructive"
                      onConfirm={async () => {
                        await remove.mutateAsync(groupId)
                        await navigate({ to: "/alerts/groups" })
                      }}
                    />
                  )}
                </>
              }
            />

            <div className="flex flex-col gap-6">
              {group.data.enabled ? null : (
                <Callout type="warning" title="This group is disabled">
                  None of its alerts are being checked and nothing will be sent.
                  Turn the group on with the switch above to start monitoring
                  its servers.
                </Callout>
              )}

              <div className="metric-stat-grid">
                <MetricStatCard
                  title="Servers"
                  value={group.data.servers.length}
                  formatValue={(value) => formatCount(Math.round(value))}
                  detail={
                    group.data.servers.length === 0
                      ? "Nothing is being checked"
                      : "Inherit these alerts"
                  }
                  valueClassName={
                    group.data.servers.length === 0 ? "text-warning" : undefined
                  }
                  animate={false}
                />
                <MetricStatCard
                  title="Alerts"
                  value={group.data.ruleCount}
                  formatValue={(value) => formatCount(Math.round(value))}
                  detail={`${rules.data?.filter((rule) => rule.enabled).length ?? 0} enabled`}
                  animate={false}
                />
                <MetricStatCard
                  title="Firing now"
                  value={group.data.firingCount}
                  formatValue={(value) => formatCount(Math.round(value))}
                  detail={
                    group.data.firingCount === 0
                      ? "Everything is healthy"
                      : "Needs attention"
                  }
                  valueClassName={attentionCountColorClass(
                    group.data.firingCount
                  )}
                  animate={false}
                />
              </div>

              <div className="flex flex-col gap-3">
                <SectionHeading icon={Server} title="Servers" />
                {group.data.servers.length > 0 ? (
                  <ul className="flex flex-wrap gap-2">
                    {group.data.servers.map((server) => (
                      <li key={server.id}>
                        <Link
                          to="/servers/$serverId"
                          params={{ serverId: String(server.id) }}
                          className="rounded-full border border-border bg-card px-3 py-1 text-sm text-foreground transition-colors hover:border-primary/50"
                        >
                          {server.name}
                        </Link>
                      </li>
                    ))}
                  </ul>
                ) : (
                  <p className="text-sm text-muted-foreground">
                    No servers in this group yet, so its alerts aren&apos;t
                    checking anything.
                  </p>
                )}
              </div>

              <div className="flex flex-col gap-3">
                <SectionHeading
                  icon={Zap}
                  title="Alerts"
                  action={<AddAlertDialog groupId={groupId} />}
                />
                {rules.data && rules.data.length > 0 ? (
                  <AlertRulesTable rules={rules.data} />
                ) : (
                  <EmptyState
                    icon={Zap}
                    title="No alerts in this group"
                    description="Add an alert and it will apply to every server in the group."
                  />
                )}
              </div>

              <RecentActivity groupId={groupId} />
            </div>
          </>
        ) : null}
      </QueryStatusShell>
    </section>
  )
}

export { AlertGroupView }
