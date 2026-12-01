import { FolderKanban, History, Webhook } from "lucide-react"

import { PageTabLink, PageTabs } from "@/components/page-tabs"

/** Section navigation shared by the top-level pages under /alerts. */
function AlertsTabs() {
  return (
    <PageTabs label="Alert sections">
      <PageTabLink to="/alerts/groups" icon={FolderKanban}>
        Groups
      </PageTabLink>
      <PageTabLink to="/alerts/destinations" icon={Webhook}>
        Destinations
      </PageTabLink>
      <PageTabLink to="/alerts/history" icon={History}>
        History
      </PageTabLink>
    </PageTabs>
  )
}

export { AlertsTabs }
