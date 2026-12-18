import { ArrowLeftIcon, ShieldIcon } from "lucide-react"
import { useNavigate } from "react-router"

import { UserMenu } from "@/features/auth"
import { SidebarNav } from "@/shared/components/sidebar-nav"
import { DropdownMenuItem } from "@/shared/ui/dropdown-menu"
import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarHeader,
  SidebarRail,
} from "@/shared/ui/sidebar"

import { platformNavigation } from "./navigation"

export function PlatformSidebar() {
  const navigate = useNavigate()

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader>
        <div className="flex h-12 items-center gap-2 overflow-hidden p-2">
          <div className="flex aspect-square size-8 shrink-0 items-center justify-center bg-sidebar-primary text-sidebar-primary-foreground">
            <ShieldIcon className="size-4" />
          </div>
          <div className="grid flex-1 text-left text-sm leading-tight group-data-[collapsible=icon]:hidden">
            <span className="truncate font-medium">Platform</span>
            <span className="truncate text-xs text-muted-foreground">Administration</span>
          </div>
        </div>
      </SidebarHeader>
      <SidebarContent>
        <SidebarNav label="Platform" items={platformNavigation} />
      </SidebarContent>
      <SidebarFooter>
        <UserMenu>
          <DropdownMenuItem onClick={() => navigate("/app")}>
            <ArrowLeftIcon />
            Back to workspace
          </DropdownMenuItem>
        </UserMenu>
      </SidebarFooter>
      <SidebarRail />
    </Sidebar>
  )
}
