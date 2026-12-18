import { Outlet } from "react-router"

import { SidebarInset, SidebarProvider } from "@/shared/ui/sidebar"

import { PlatformHeader } from "./PlatformHeader"
import { PlatformSidebar } from "./PlatformSidebar"

/** Shell of the platform administration space (/platform). Independent of any organization. */
export function PlatformLayout() {
  return (
    <SidebarProvider>
      <PlatformSidebar />
      <SidebarInset>
        <PlatformHeader />
        <div className="flex flex-1 flex-col gap-6 p-4 md:p-6">
          <Outlet />
        </div>
      </SidebarInset>
    </SidebarProvider>
  )
}
