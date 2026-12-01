import { Bell, History, LineChart, Settings } from "lucide-react"

import { PageTabLink, PageTabs } from "@/components/page-tabs"
import { useMetricDefaultRange } from "@/hooks/use-metric-default-range"

type ServerTabsProps = {
  serverId: number
}

/** Section navigation shared by every page of a server. */
function ServerTabs({ serverId }: ServerTabsProps) {
  const { defaultRange } = useMetricDefaultRange()
  const params = { serverId: String(serverId) }

  return (
    <PageTabs label="Server sections">
      <PageTabLink
        to="/servers/$serverId"
        params={params}
        search={{ range: defaultRange }}
        activeOptions={{ exact: true, includeSearch: false }}
        icon={LineChart}
      >
        Overview
      </PageTabLink>
      <PageTabLink
        to="/servers/$serverId/incidents"
        params={params}
        icon={History}
      >
        Incidents
      </PageTabLink>
      <PageTabLink to="/servers/$serverId/alerts" params={params} icon={Bell}>
        Alerts
      </PageTabLink>
      <PageTabLink
        to="/servers/$serverId/settings"
        params={params}
        icon={Settings}
      >
        Settings
      </PageTabLink>
    </PageTabs>
  )
}

export { ServerTabs }
