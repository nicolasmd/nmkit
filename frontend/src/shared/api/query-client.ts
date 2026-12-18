import { QueryClient } from "@tanstack/react-query"

import { isApiError } from "./errors"

const MAX_RETRIES = 2

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      // A 4xx will not change on retry; only network and server errors are retried.
      retry: (failureCount, error) =>
        failureCount < MAX_RETRIES && !(isApiError(error) && error.status >= 400 && error.status < 500),
    },
    mutations: {
      retry: false,
    },
  },
})
