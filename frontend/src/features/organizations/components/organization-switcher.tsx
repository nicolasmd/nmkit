import { CheckIcon, ChevronsUpDownIcon, PlusIcon } from "lucide-react"
import { useLocation, useNavigate } from "react-router"

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/shared/ui/dropdown-menu"
import { SidebarMenu, SidebarMenuButton, SidebarMenuItem } from "@/shared/ui/sidebar"

import { useActiveOrganization } from "../active-organization"
import { useMyOrganizations } from "../api/organizations.queries"
import { organizationPath } from "../paths"

/**
 * Lists the user's organizations; picking one opens the same section in it
 * (`/app/o1/members` → `/app/o2/members`). Deeper paths are dropped: a resource
 * of one organization does not exist in another.
 */
export function OrganizationSwitcher({ newOrganizationHref }: { newOrganizationHref: string }) {
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const organization = useActiveOrganization()
  const { data: organizations = [] } = useMyOrganizations()
  // pathname is /app/:organizationId/:section/...
  const section = pathname.split("/")[3] ?? ""
  const select = (id: string) => navigate(organizationPath(id, section))

  return (
    <SidebarMenu>
      <SidebarMenuItem>
        <DropdownMenu>
          <DropdownMenuTrigger
            render={<SidebarMenuButton size="lg" className="data-popup-open:bg-sidebar-accent" />}
          >
            <div className="flex aspect-square size-8 items-center justify-center bg-sidebar-primary text-sm font-semibold text-sidebar-primary-foreground">
              {organization.name?.[0]?.toUpperCase() ?? "?"}
            </div>
            <div className="grid flex-1 text-left text-sm leading-tight">
              <span className="truncate font-medium">{organization.name}</span>
              <span className="truncate text-xs text-muted-foreground capitalize">
                {organization.role?.toLowerCase()}
              </span>
            </div>
            <ChevronsUpDownIcon className="ml-auto" />
          </DropdownMenuTrigger>
          <DropdownMenuContent className="min-w-56">
            <DropdownMenuGroup>
              <DropdownMenuLabel>Organizations</DropdownMenuLabel>
              {organizations.map((item) => (
                <DropdownMenuItem key={item.id} onClick={() => item.id && select(item.id)}>
                  <span className="truncate">{item.name}</span>
                  {item.id === organization.id && <CheckIcon className="ml-auto" />}
                </DropdownMenuItem>
              ))}
            </DropdownMenuGroup>
            <DropdownMenuSeparator />
            <DropdownMenuItem onClick={() => navigate(newOrganizationHref)}>
              <PlusIcon />
              New organization
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </SidebarMenuItem>
    </SidebarMenu>
  )
}
