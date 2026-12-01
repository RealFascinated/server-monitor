import { useEffect, useState } from "react"

import {
  pageTabActiveClassName,
  pageTabClassName,
} from "@/components/page-tabs"
import { cn } from "@/lib/utils"

const ACCOUNT_SECTIONS = [
  { id: "profile", label: "Profile" },
  { id: "security", label: "Security" },
  { id: "tokens", label: "Tokens" },
  { id: "preferences", label: "Preferences" },
] as const

/** Returns the id of the last section whose top has scrolled past the header. */
function findActiveSectionId() {
  if (window.innerHeight + window.scrollY >= document.body.scrollHeight - 4) {
    return ACCOUNT_SECTIONS[ACCOUNT_SECTIONS.length - 1].id
  }
  let activeId: string = ACCOUNT_SECTIONS[0].id
  for (const section of ACCOUNT_SECTIONS) {
    const element = document.getElementById(section.id)
    if (element && element.getBoundingClientRect().top <= 140) {
      activeId = section.id
    }
  }
  return activeId
}

/**
 * Section navigation for the account page: a sticky vertical list on desktop
 * and a horizontally scrollable pill row on mobile, with scroll-spy highlight.
 */
function AccountSettingsNav() {
  const [activeId, setActiveId] = useState<string>(ACCOUNT_SECTIONS[0].id)

  useEffect(() => {
    function handleScroll() {
      setActiveId(findActiveSectionId())
    }
    handleScroll()
    window.addEventListener("scroll", handleScroll, { passive: true })
    window.addEventListener("resize", handleScroll)
    return () => {
      window.removeEventListener("scroll", handleScroll)
      window.removeEventListener("resize", handleScroll)
    }
  }, [])

  function handleSelect(sectionId: string) {
    document
      .getElementById(sectionId)
      ?.scrollIntoView({ behavior: "smooth", block: "start" })
    setActiveId(sectionId)
  }

  return (
    <nav
      aria-label="Account sections"
      className="sticky top-[var(--metrics-header-offset,0px)] z-10 -mx-4 flex overflow-x-auto border-b border-border bg-background px-4 sm:-mx-6 sm:px-6 lg:top-[calc(var(--metrics-header-offset,0px)+1.5rem)] lg:mx-0 lg:flex-col lg:gap-1 lg:self-start lg:overflow-visible lg:border-b-0 lg:bg-transparent lg:px-0"
    >
      {ACCOUNT_SECTIONS.map((section) => (
        <button
          key={section.id}
          type="button"
          onClick={() => handleSelect(section.id)}
          aria-current={activeId === section.id ? "true" : undefined}
          className={cn(
            pageTabClassName,
            "flex-none lg:justify-start lg:rounded-md lg:border-b-0 lg:py-1.5 lg:text-left",
            activeId === section.id
              ? [pageTabActiveClassName, "lg:bg-muted"]
              : "lg:hover:bg-muted/50"
          )}
        >
          {section.label}
        </button>
      ))}
    </nav>
  )
}

export { AccountSettingsNav }
