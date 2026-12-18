import type { RouteObject } from "react-router"

import { requirePlatformAccess } from "@/features/access"
import { PlatformLayout } from "@/layouts/platform/PlatformLayout"
import { PlatformOverviewPage } from "@/pages/platform/PlatformOverviewPage"
import { isFeatureEnabled } from "@/shared/config/app-config"
import { page } from "@/shared/lib/route-handle"

/** Platform administration space: /platform/..., for platform administrators only. */
export const platformRoutes: RouteObject[] = isFeatureEnabled("platform")
  ? [
      {
        path: "/platform",
        loader: requirePlatformAccess,
        element: <PlatformLayout />,
        children: [{ index: true, handle: page("Overview"), element: <PlatformOverviewPage /> }],
      },
    ]
  : []
