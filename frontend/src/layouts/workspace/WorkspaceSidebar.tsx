import { SettingsIcon, ShieldIcon } from "lucide-react"
import { useNavigate } from "react-router"

import { hasPlatformAccess } from "@/features/access"
import { useMe, UserMenu } from "@/features/auth"
import { newOrganizationPath } from "@/features/onboarding"
import { OrganizationSwitcher, organizationPath, useActiveOrganization } from "@/features/organizations"
import { SidebarNav } from "@/shared/components/sidebar-nav"
import { isFeatureEnabled } from "@/shared/config/app-config"
import { DropdownMenuItem } from "@/shared/ui/dropdown-menu"
import { Sidebar, SidebarContent, SidebarFooter, SidebarHeader, SidebarRail } from "@/shared/ui/sidebar"

import { workspaceNavigation } from "./navigation"

export function WorkspaceSidebar() {
  const navigate = useNavigate()
  const { data: user } = useMe()
  const organization = useActiveOrganization()
  const organizationId = organization.id ?? ""

  return (
    <Sidebar collapsible="icon">
      <SidebarHeader>
        <OrganizationSwitcher newOrganizationHref={newOrganizationPath} />
      </SidebarHeader>
      <SidebarContent>
        <SidebarNav label="Workspace" items={workspaceNavigation(organizationId)} />
      </SidebarContent>
      <SidebarFooter>
        <UserMenu>
          <DropdownMenuItem onClick={() => navigate(organizationPath(organizationId, "settings"))}>
            <SettingsIcon />
            Settings
          </DropdownMenuItem>
          {isFeatureEnabled("platform") && hasPlatformAccess(user) && (
            <DropdownMenuItem onClick={() => navigate("/platform")}>
              <ShieldIcon />
              Platform administration
            </DropdownMenuItem>
          )}
        </UserMenu>
      </SidebarFooter>
      <SidebarRail />
    </Sidebar>
  )
}
