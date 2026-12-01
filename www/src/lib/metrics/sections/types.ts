import type { LucideIcon } from "lucide-react"
import type { ReactNode } from "react"

type MetricsSectionLeaf = {
  kind: "leaf"
  id: string
  title: string
  sectionKind?: string
  navLabel?: string
  navPercent?: number | null
  navPercentTooltip?: string
  icon: LucideIcon
  description?: string
  /** Render the section as a collapsible body that starts closed. */
  collapsedByDefault?: boolean
  render: () => ReactNode
}

type MetricsSectionGroup = {
  kind: "group"
  id: string
  title: string
  icon: LucideIcon
  showChildCount?: boolean
  children: MetricsSectionNode[]
}

type MetricsSectionNode = MetricsSectionLeaf | MetricsSectionGroup

function isMetricsSectionGroup(
  node: MetricsSectionNode
): node is MetricsSectionGroup {
  return node.kind === "group"
}

function metricsSectionNavLabel(section: MetricsSectionLeaf): string {
  return section.navLabel ?? section.title
}

export type { MetricsSectionGroup, MetricsSectionLeaf, MetricsSectionNode }
export { isMetricsSectionGroup, metricsSectionNavLabel }
