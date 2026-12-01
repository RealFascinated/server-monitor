import { TanStackRouterDevtoolsPanel } from "@tanstack/react-router-devtools"
import { TanStackDevtools } from "@tanstack/react-devtools"

export function Devtools() {
  return (
    <TanStackDevtools
      config={{
        position: "bottom-right",
        // Only show the trigger on hover so it never covers page content on touch screens.
        hideUntilHover: true,
        triggerMode: "fixed",
      }}
      plugins={[
        {
          name: "Tanstack Router",
          render: <TanStackRouterDevtoolsPanel />,
        },
      ]}
    />
  )
}
