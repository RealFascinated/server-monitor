import { describe, expect, it } from "vitest"

import { findUncoveredServers } from "@/lib/alerts/overview"
import type { AlertGroup } from "@/lib/api/user/alerts"
import type { ServerResponse } from "@/lib/api/user/servers"

function group(
  id: number,
  serverIds: number[],
  enabled = true,
  ruleCount = 1
): AlertGroup {
  return {
    id,
    name: `g${id}`,
    autoAddServers: false,
    enabled,
    defaultGroup: false,
    destinations: [],
    servers: serverIds.map((serverId) => ({
      id: serverId,
      name: `s${serverId}`,
    })),
    ruleCount,
    firingCount: 0,
    createdAt: "2026-01-01T00:00:00Z",
  }
}

const servers = [1, 2, 3].map(
  (serverId) => ({ serverId, serverName: `s${serverId}` }) as ServerResponse
)

function uncoveredIds(groups: AlertGroup[]): number[] {
  return findUncoveredServers(groups, servers).map((server) => server.serverId)
}

describe("findUncoveredServers", () => {
  it("lists servers that are in no group", () => {
    expect(uncoveredIds([group(1, [1, 2])])).toEqual([3])
  })

  it("ignores disabled groups", () => {
    expect(uncoveredIds([group(1, [1], false), group(2, [2])])).toEqual([1, 3])
  })

  it("counts a group without rules as coverage", () => {
    expect(uncoveredIds([group(1, [1, 2], true, 0)])).toEqual([3])
  })

  it("returns nothing when every server is in a group", () => {
    expect(uncoveredIds([group(1, [1, 2, 3])])).toEqual([])
  })
})
