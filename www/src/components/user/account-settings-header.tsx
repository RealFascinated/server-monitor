import { User } from "lucide-react"

import { PageHeader } from "@/components/page-header"

function AccountSettingsHeader() {
  return <PageHeader sticky icon={User} title="Account" />
}

export { AccountSettingsHeader }
