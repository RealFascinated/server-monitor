import { KeyRound } from "lucide-react"
import { useState } from "react"

import { AccountCard } from "@/components/user/account-section"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog"
import { ChangePasswordForm } from "@/components/user/change-password-form"

/** Password row with a button that opens the change-password form in a dialog. */
function ChangePasswordDialog() {
  const [open, setOpen] = useState(false)

  return (
    <AccountCard>
      <div className="flex items-center justify-between gap-4 px-4 py-3.5">
        <div className="flex min-w-0 flex-col gap-1">
          <h3 className="text-sm font-semibold text-foreground">Password</h3>
          <p className="text-xs text-muted-foreground">
            Choose a strong password you do not use elsewhere.
          </p>
        </div>
        <Dialog open={open} onOpenChange={setOpen}>
          <DialogTrigger asChild>
            <Button type="button" variant="outline" size="sm">
              <KeyRound className="size-4" />
              Change password
            </Button>
          </DialogTrigger>
          <DialogContent>
            <DialogHeader>
              <DialogTitle>Change password</DialogTitle>
              <DialogDescription>
                Enter your current password and choose a new one.
              </DialogDescription>
            </DialogHeader>
            <ChangePasswordForm onSuccess={() => setOpen(false)} />
          </DialogContent>
        </Dialog>
      </div>
    </AccountCard>
  )
}

export { ChangePasswordDialog }
