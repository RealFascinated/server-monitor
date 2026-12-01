import { Server } from "lucide-react"

import { CreateServerDialog } from "@/components/user/create-server-dialog"
import { PageHeader } from "@/components/page-header"

function ServersHeader() {
  return (
    <PageHeader
      icon={Server}
      title="Servers"
      actions={<CreateServerDialog />}
    />
  )
}

export { ServersHeader }
