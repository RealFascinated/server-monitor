import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { ChevronDown, LogOut, Monitor, Trash2 } from "lucide-react"
import { useState } from "react"

import { ConfirmDialog } from "@/components/confirm-dialog"
import { QueryStatusShell } from "@/components/query-status-shell"
import { SimpleTooltip } from "@/components/simple-tooltip"
import { Button } from "@/components/ui/button"
import { AccountCard } from "@/components/user/account-section"
import {
  revokeOtherUserSessions,
  revokeUserSession,
} from "@/lib/api/user/sessions"
import type { UserSession } from "@/lib/api/user/sessions"
import {
  userSessionsQueryKey,
  userSessionsQueryOptions,
} from "@/lib/api/user/sessions.queries"
import { formatRelativeTime } from "@/lib/formatter"
import { toastMutationError, toastSuccess } from "@/lib/toast"
import { cn } from "@/lib/utils"

function sessionCountLabel(count: number) {
  if (count === 1) return "1 active session"
  return `${count} active sessions`
}

function RevokeSessionButton({ session }: { session: UserSession }) {
  const queryClient = useQueryClient()

  const mutation = useMutation({
    mutationFn: () => revokeUserSession(session.id),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: userSessionsQueryKey })
      toastSuccess("Session revoked")
    },
    onError: (error) => {
      toastMutationError("Could not revoke session", error, "Request failed")
    },
  })

  return (
    <ConfirmDialog
      trigger={
        <Button
          type="button"
          variant="ghost"
          size="icon-sm"
          className="text-muted-foreground hover:bg-transparent hover:text-error"
          aria-label="Revoke session"
        >
          <Trash2 className="size-4" />
        </Button>
      }
      title="Revoke session"
      triggerTooltip="Revoke session"
      description="Sign out this device? It will need to sign in again."
      confirmLabel="Revoke"
      confirmVariant="destructive"
      onConfirm={async () => {
        await mutation.mutateAsync()
      }}
    />
  )
}

function RevokeOtherSessionsButton({ disabled }: { disabled: boolean }) {
  const queryClient = useQueryClient()

  const mutation = useMutation({
    mutationFn: revokeOtherUserSessions,
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: userSessionsQueryKey })
      toastSuccess("Other sessions revoked")
    },
    onError: (error) => {
      toastMutationError(
        "Could not revoke other sessions",
        error,
        "Request failed"
      )
    },
  })

  return (
    <ConfirmDialog
      trigger={
        <Button
          type="button"
          variant="outline"
          size="sm"
          disabled={disabled || mutation.isPending}
        >
          <LogOut className="size-4" />
          Sign out others
        </Button>
      }
      title="Sign out other devices"
      description="End every other active session. This device stays signed in."
      confirmLabel="Sign out others"
      confirmVariant="destructive"
      onConfirm={async () => {
        await mutation.mutateAsync()
      }}
    />
  )
}

function sessionDeviceLabel(session: UserSession) {
  return session.deviceLabel ?? "Unknown device"
}

function sessionSubtitle(session: UserSession) {
  const signedIn = `Signed in ${formatRelativeTime(session.createdAt)}`
  if (session.locationLabel) {
    return `${session.locationLabel} · ${signedIn}`
  }
  return signedIn
}

const COLLAPSED_SESSION_COUNT = 3

function UserSessionsSection() {
  const [expanded, setExpanded] = useState(false)
  const sessionsQuery = useQuery(userSessionsQueryOptions())
  const sessions = [...(sessionsQuery.data ?? [])].sort((first, second) => {
    if (first.current !== second.current) {
      return first.current ? -1 : 1
    }
    return Date.parse(second.createdAt) - Date.parse(first.createdAt)
  })
  const visibleSessions = expanded
    ? sessions
    : sessions.slice(0, COLLAPSED_SESSION_COUNT)
  const otherSessions = sessions.filter((session) => !session.current)
  const sessionDescription =
    sessions.length > 0
      ? sessionCountLabel(sessions.length)
      : "Devices currently signed in to your account."

  return (
    <AccountCard
      title="Active sessions"
      description={sessionDescription}
      action={
        !sessionsQuery.error && !sessionsQuery.isPending ? (
          <RevokeOtherSessionsButton disabled={otherSessions.length === 0} />
        ) : null
      }
    >
      <QueryStatusShell
        error={sessionsQuery.error}
        isPending={sessionsQuery.isPending}
        loadingMessage="Loading sessions…"
        fallbackMessage="Failed to load sessions"
        fallbackTitle="Could not load sessions"
      >
        <div className="flex flex-col">
          {sessions.length === 0 ? (
            <p className="px-4 py-6 text-center text-sm text-muted-foreground">
              No active sessions.
            </p>
          ) : (
            <ul className="flex flex-col divide-y divide-border">
              {visibleSessions.map((session) => (
                <li
                  key={session.id}
                  className={cn(
                    "flex items-center gap-3 px-4 py-2.5",
                    session.current && "bg-primary/5"
                  )}
                >
                  <div
                    className={cn(
                      "flex size-8 shrink-0 items-center justify-center rounded-sm",
                      session.current
                        ? "bg-primary/10 text-primary"
                        : "bg-muted text-muted-foreground"
                    )}
                  >
                    <Monitor className="size-4" />
                  </div>

                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="text-sm font-medium">
                        {sessionDeviceLabel(session)}
                      </p>
                      {session.current ? (
                        <span className="rounded-sm bg-primary/10 px-1.5 py-0.5 text-xs font-semibold tracking-wide text-primary uppercase">
                          This device
                        </span>
                      ) : null}
                    </div>
                    <SimpleTooltip content={sessionSubtitle(session)}>
                      <p className="text-xs text-muted-foreground">
                        {sessionSubtitle(session)}
                      </p>
                    </SimpleTooltip>
                  </div>

                  {session.current ? null : (
                    <RevokeSessionButton session={session} />
                  )}
                </li>
              ))}
            </ul>
          )}
          {sessions.length > COLLAPSED_SESSION_COUNT ? (
            <button
              type="button"
              onClick={() => setExpanded((current) => !current)}
              aria-expanded={expanded}
              className="flex items-center justify-center gap-1.5 border-t border-border px-4 py-2.5 text-sm text-muted-foreground transition-colors hover:bg-muted/40 hover:text-foreground"
            >
              {expanded ? "Show fewer" : `Show all ${sessions.length}`}
              <ChevronDown
                className={cn(
                  "size-4 transition-transform",
                  expanded && "rotate-180"
                )}
              />
            </button>
          ) : null}
        </div>
      </QueryStatusShell>
    </AccountCard>
  )
}

export { UserSessionsSection }
