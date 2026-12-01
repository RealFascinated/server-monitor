import type { AlertGroup } from "@/lib/api/user/alerts"
import type { ServerResponse } from "@/lib/api/user/servers"

/**
 * Servers that sit in no enabled alert group, so no alert checks them. A
 * disabled group evaluates nothing, so it never counts as coverage.
 */
function findUncoveredServers(
  groups: AlertGroup[],
  servers: ServerResponse[]
): ServerResponse[] {
  const covered = new Set(
    groups
      .filter((group) => group.enabled)
      .flatMap((group) => group.servers.map((server) => server.id))
  )

  return servers.filter((server) => !covered.has(server.serverId))
}

export { findUncoveredServers }
