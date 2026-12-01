import { useSyncExternalStore } from "react"

const STORAGE_KEY = "metrics-section-expansion"

type ExpansionOverrides = Record<string, boolean>

const listeners = new Set<() => void>()
let cachedOverrides: ExpansionOverrides | null = null

function readOverrides(): ExpansionOverrides {
  if (cachedOverrides) {
    return cachedOverrides
  }

  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    cachedOverrides = raw ? (JSON.parse(raw) as ExpansionOverrides) : {}
  } catch {
    cachedOverrides = {}
  }

  return cachedOverrides
}

/** Key under which the "Advanced charts" panel of a section is persisted. */
function advancedChartsExpansionKey(sectionId: string): string {
  return `${sectionId}:advanced`
}

/**
 * Persists whether a collapsible metric section (or its advanced chart panel)
 * is open, so the user's choice survives reloads and server switches.
 */
function setMetricSectionExpanded(key: string, expanded: boolean) {
  const overrides = readOverrides()
  if (overrides[key] === expanded) {
    return
  }

  cachedOverrides = { ...overrides, [key]: expanded }
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(cachedOverrides))
  } catch {
    // Storage may be unavailable (private mode); the in-memory state still applies.
  }

  for (const listener of listeners) {
    listener()
  }
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/**
 * Reads the persisted open state for `key`, falling back to `defaultExpanded`
 * when the user has never toggled it.
 */
function useMetricSectionExpanded(
  key: string,
  defaultExpanded: boolean
): boolean {
  return useSyncExternalStore(
    subscribe,
    () => readOverrides()[key] ?? defaultExpanded,
    () => defaultExpanded
  )
}

export {
  advancedChartsExpansionKey,
  setMetricSectionExpanded,
  useMetricSectionExpanded,
}
