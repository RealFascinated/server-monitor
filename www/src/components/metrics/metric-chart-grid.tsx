import { ChevronRight } from "lucide-react"

import { MetricChartCard } from "@/components/metrics/metric-chart-card"
import type { MetricChartConfig } from "@/lib/metrics/chart-config"
import {
  advancedChartsExpansionKey,
  setMetricSectionExpanded,
  useMetricSectionExpanded,
} from "@/lib/metrics/sections/expansion"
import { hasSeriesData } from "@/lib/metrics/series"
import type { MetricsTimeGrid } from "@/lib/metrics/timestamps"
import { cn } from "@/lib/utils"

type MetricChartGridProps = {
  sectionId: string
  timeGrid: MetricsTimeGrid
  charts: MetricChartConfig[]
}

type ChartCardsProps = {
  timeGrid: MetricsTimeGrid
  charts: MetricChartConfig[]
}

function ChartCards({ timeGrid, charts }: ChartCardsProps) {
  return (
    <div className="metric-chart-grid-container">
      <div className="metric-chart-grid">
        {charts.map((chart) => (
          <MetricChartCard
            key={chart.title}
            timeGrid={timeGrid}
            title={chart.title}
            description={chart.description}
            series={chart.series}
            valueFormatter={chart.valueFormatter}
            seriesFormatters={chart.seriesFormatters}
            yRange={chart.yRange}
            thresholds={chart.thresholds}
            rightYRange={chart.rightYRange}
            rightThresholds={chart.rightThresholds}
            rightValueFormatter={chart.rightValueFormatter}
            showCurrentValues={chart.showCurrentValues}
            mode={chart.mode}
            tooltipColumnSize={chart.tooltipColumnSize}
            tooltipSort={chart.tooltipSort}
          />
        ))}
      </div>
    </div>
  )
}

/**
 * Chart grid of one metric section. Charts flagged `advanced` sit behind a
 * persisted toggle so the key charts stay near the top of the page.
 */
function MetricChartGrid({
  sectionId,
  timeGrid,
  charts,
}: MetricChartGridProps) {
  const visibleCharts = charts.filter((chart) => hasSeriesData(chart.series))
  const primaryCharts = visibleCharts.filter((chart) => !chart.advanced)
  const advancedCharts = visibleCharts.filter((chart) => chart.advanced)
  const advancedKey = advancedChartsExpansionKey(sectionId)
  const advancedExpanded = useMetricSectionExpanded(advancedKey, false)

  if (visibleCharts.length === 0) {
    return null
  }

  return (
    <div className="flex flex-col gap-4">
      {primaryCharts.length > 0 ? (
        <ChartCards timeGrid={timeGrid} charts={primaryCharts} />
      ) : null}
      {advancedCharts.length > 0 ? (
        <>
          <button
            type="button"
            aria-expanded={advancedExpanded}
            onClick={() =>
              setMetricSectionExpanded(advancedKey, !advancedExpanded)
            }
            className="flex w-fit items-center gap-1.5 rounded-md px-1 py-0.5 text-sm font-medium text-muted-foreground hover:text-foreground"
          >
            <ChevronRight
              className={cn(
                "size-4 transition-transform",
                advancedExpanded && "rotate-90"
              )}
              aria-hidden
            />
            Advanced charts ({advancedCharts.length})
          </button>
          {advancedExpanded ? (
            <ChartCards timeGrid={timeGrid} charts={advancedCharts} />
          ) : null}
        </>
      ) : null}
    </div>
  )
}

export { MetricChartGrid }
