import { TimestampCell } from "@/components/timestamp-cell"
import { SettingsPreferenceRow } from "@/components/settings/settings-preference-row"
import { ThemeSwitcher } from "@/components/theme-switcher"
import { AccountCard, AccountSection } from "@/components/user/account-section"
import { AccountSettingsNav } from "@/components/user/account-settings-nav"
import { ChangePasswordDialog } from "@/components/user/change-password-dialog"
import { ApiTokensSection } from "@/components/user/api-tokens-section"
import { UserSessionsSection } from "@/components/user/user-sessions-section"
import { UserRoleBadge } from "@/components/user/user-role-badge"
import { SettingsToggle } from "@/components/ui/settings-toggle"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select"
import { useMetricDefaultRange } from "@/hooks/use-metric-default-range"
import { useMetricRefreshInterval } from "@/hooks/use-metric-refresh-interval"
import { useTemperatureUnit } from "@/hooks/use-temperature-unit"
import {
  SIDEBAR_COLUMNS,
  useSidebarColumnVisibility,
} from "@/hooks/use-sidebar-column-visibility"
import type { SidebarColumnId } from "@/hooks/use-sidebar-column-visibility"
import { useSidebarDetailedMode } from "@/hooks/use-sidebar-detailed-mode"
import type { User } from "@/lib/auth/types"
import type { MetricRefreshInterval } from "@/lib/metrics/refresh-interval"
import { METRIC_REFRESH_INTERVAL_OPTIONS } from "@/lib/metrics/refresh-interval"
import type { TemperatureUnit } from "@/lib/metrics/temperature"
import { TEMPERATURE_UNIT_OPTIONS } from "@/lib/metrics/temperature"
import type { MetricTimeRange } from "@/lib/metrics/range"
import { METRIC_RANGE_OPTIONS } from "@/lib/metrics/range"

const SIDEBAR_COLUMN_LABELS: Record<SidebarColumnId, string> = {
  cpu: "CPU",
  ram: "Memory",
}

type AccountSettingsViewProps = {
  user: User
}

/** Small caps label separating groups of rows inside the preferences card. */
function PreferenceGroupLabel({ children }: { children: string }) {
  return (
    <p className="bg-muted/40 px-4 py-2 text-xs font-semibold tracking-wide text-muted-foreground uppercase">
      {children}
    </p>
  )
}

function AccountSettingsView({ user }: AccountSettingsViewProps) {
  const { refreshInterval, setRefreshInterval } = useMetricRefreshInterval()
  const { defaultRange, setDefaultRange } = useMetricDefaultRange()
  const { temperatureUnit, setTemperatureUnit } = useTemperatureUnit()
  const { detailed, setDetailed } = useSidebarDetailedMode()
  const { visibility, setColumnVisible } = useSidebarColumnVisibility()

  return (
    <div className="flex flex-col gap-6 pt-4 lg:grid lg:grid-cols-[11rem_minmax(0,1fr)] lg:gap-10 lg:pt-6">
      <AccountSettingsNav />

      <div className="flex max-w-3xl min-w-0 flex-col gap-6">
        <AccountSection
          id="profile"
          title="Profile"
          description="Your account identity and membership."
        >
          <AccountCard>
            <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-4">
              <div className="flex min-w-0 flex-col gap-1">
                <div className="flex flex-wrap items-center gap-2.5">
                  <p className="truncate font-medium text-base text-foreground">
                    {user.email}
                  </p>
                  <UserRoleBadge role={user.role} />
                </div>
                <p className="text-sm text-muted-foreground">
                  Member since{" "}
                  <TimestampCell
                    iso={user.createdAt}
                    className="underline decoration-dotted underline-offset-[3px]"
                  />
                </p>
              </div>
            </div>
          </AccountCard>
        </AccountSection>

        <AccountSection
          id="security"
          title="Security"
          description="Your sign-in password and the devices signed in to your account."
        >
          <ChangePasswordDialog />
          <UserSessionsSection />
        </AccountSection>

        <AccountSection
          id="tokens"
          title="Tokens"
          description="Credentials for MCP clients and scripts."
        >
          <ApiTokensSection />
        </AccountSection>

        <AccountSection
          id="preferences"
          title="Preferences"
          description="How Monitor looks and behaves on this device."
        >
          <AccountCard className="[&>*:not(:last-child)]:border-b [&>*:not(:last-child)]:border-border">
            <PreferenceGroupLabel>Appearance</PreferenceGroupLabel>
            <SettingsPreferenceRow
              label="Theme"
              description="Light, dark, or match your system setting."
              control={<ThemeSwitcher />}
            />
            <PreferenceGroupLabel>Metrics</PreferenceGroupLabel>
            <SettingsPreferenceRow
              label="Time frame"
              description="Preset range when opening a server's metrics."
              control={
                <Select
                  value={defaultRange}
                  onValueChange={(value) =>
                    setDefaultRange(value as MetricTimeRange)
                  }
                >
                  <SelectTrigger className="w-full sm:w-[180px]">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {METRIC_RANGE_OPTIONS.map((option) => (
                      <SelectItem key={option.value} value={option.value}>
                        {option.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              }
            />
            <SettingsPreferenceRow
              label="Temperature unit"
              description="How temperatures appear in charts and alerts."
              control={
                <Select
                  value={temperatureUnit}
                  onValueChange={(value) =>
                    setTemperatureUnit(value as TemperatureUnit)
                  }
                >
                  <SelectTrigger className="w-full sm:w-[180px]">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {TEMPERATURE_UNIT_OPTIONS.map((option) => (
                      <SelectItem key={option.value} value={option.value}>
                        {option.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              }
            />
            <SettingsPreferenceRow
              label="Refresh interval"
              description="How often open metric views poll for new data."
              control={
                <Select
                  value={refreshInterval}
                  onValueChange={(value) =>
                    setRefreshInterval(value as MetricRefreshInterval)
                  }
                >
                  <SelectTrigger className="w-full sm:w-[180px]">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {METRIC_REFRESH_INTERVAL_OPTIONS.map((option) => (
                      <SelectItem key={option.value} value={option.value}>
                        {option.label}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              }
            />
            <PreferenceGroupLabel>Sidebar</PreferenceGroupLabel>
            <SettingsPreferenceRow
              label="Detailed mode"
              description="Show live CPU and memory stats under each server name."
              control={
                <SettingsToggle
                  checked={detailed}
                  ariaLabel="Detailed mode"
                  onCheckedChange={setDetailed}
                />
              }
            />
            {detailed
              ? SIDEBAR_COLUMNS.map((column) => (
                  <SettingsPreferenceRow
                    key={column}
                    className="bg-muted/20 pl-8"
                    label={SIDEBAR_COLUMN_LABELS[column]}
                    description={`Show ${SIDEBAR_COLUMN_LABELS[column].toLowerCase()} in detailed server rows.`}
                    control={
                      <SettingsToggle
                        checked={visibility[column]}
                        ariaLabel={SIDEBAR_COLUMN_LABELS[column]}
                        onCheckedChange={(checked) =>
                          setColumnVisible(column, checked)
                        }
                      />
                    }
                  />
                ))
              : null}
          </AccountCard>
        </AccountSection>
      </div>
    </div>
  )
}

export { AccountSettingsView }
