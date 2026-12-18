import { Outlet } from "react-router"

import { EmailVerificationBanner } from "@/features/auth"
import { ActiveOrganizationBoundary, OrganizationStatusBanner } from "@/features/organizations"
import { SidebarInset, SidebarProvider } from "@/shared/ui/sidebar"

import { WorkspaceHeader } from "./WorkspaceHeader"
import { WorkspaceSidebar } from "./WorkspaceSidebar"

/** Shell of the workspace (/app/:organizationId): organization switcher, workspace navigation, banners. */
export function WorkspaceLayout() {
  return (
    <ActiveOrganizationBoundary>
      <SidebarProvider>
        <WorkspaceSidebar />
        <SidebarInset>
          <WorkspaceHeader />
          <EmailVerificationBanner />
          <OrganizationStatusBanner />
          <div className="flex flex-1 flex-col gap-6 p-4 md:p-6">
            <Outlet />
          </div>
        </SidebarInset>
      </SidebarProvider>
    </ActiveOrganizationBoundary>
  )
}
