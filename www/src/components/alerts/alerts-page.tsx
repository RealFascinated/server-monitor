import { Bell } from "lucide-react"
import type { ReactNode } from "react"

import { AlertsTabs } from "@/components/alerts/alerts-tabs"
import { PageHeader } from "@/components/page-header"
import { authenticatedPageSectionClassName } from "@/lib/layout"

type AlertsPageProps = {
  /** Primary action for the current tab, shown top right beside the title. */
  actions?: ReactNode
  children: ReactNode
}

/** Page shell shared by the Groups, Destinations and History tabs. */
function AlertsPage({ actions, children }: AlertsPageProps) {
  return (
    <section className={authenticatedPageSectionClassName}>
      <PageHeader
        icon={Bell}
        title="Alerts"
        actions={actions}
        footer={<AlertsTabs />}
      />
      {children}
    </section>
  )
}

export { AlertsPage }
