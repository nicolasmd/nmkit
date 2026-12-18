import { QueryClientProvider } from "@tanstack/react-query"
import { ReactQueryDevtools } from "@tanstack/react-query-devtools"
import { RouterProvider } from "react-router"

import { bindSessionToApiClient } from "@/features/auth"
import { queryClient } from "@/shared/api/query-client"
import { TooltipProvider } from "@/shared/ui/tooltip"

import { router } from "./router"

// A 401 from any call means the session is gone: protected routes then redirect to login.
bindSessionToApiClient(queryClient)

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <RouterProvider router={router} />
      </TooltipProvider>
      {import.meta.env.DEV && <ReactQueryDevtools buttonPosition="bottom-left" />}
    </QueryClientProvider>
  )
}

export default App
