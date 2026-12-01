import { Settings } from "lucide-react"

import { PageHeader } from "@/components/page-header"

function AdminSettingsHeader() {
  return <PageHeader sticky icon={Settings} title="Admin Settings" />
}

export { AdminSettingsHeader }
