import { ChevronsUpDownIcon, LogOutIcon } from "lucide-react"
import type { ReactNode } from "react"

import { initials } from "@/shared/lib/initials"

import { Avatar, AvatarFallback } from "@/shared/ui/avatar"
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/shared/ui/dropdown-menu"
import { SidebarMenu, SidebarMenuButton, SidebarMenuItem } from "@/shared/ui/sidebar"

import { useLogout, useMe } from "../api/auth.queries"

/**
 * The account menu at the bottom of a sidebar. Each layout passes its own
 * entries as children (settings link, switch to the other space…); log out is always last.
 */
export function UserMenu({ children }: { children?: ReactNode }) {
  const { data: user } = useMe()
  const logout = useLogout()

  const fullName = [user?.firstName, user?.lastName].filter(Boolean).join(" ")

  return (
    <SidebarMenu>
      <SidebarMenuItem>
        <DropdownMenu>
          <DropdownMenuTrigger
            render={<SidebarMenuButton size="lg" className="data-popup-open:bg-sidebar-accent" />}
          >
            <Avatar className="size-8">
              <AvatarFallback>{initials(user?.firstName, user?.lastName, user?.email)}</AvatarFallback>
            </Avatar>
            <div className="grid flex-1 text-left text-sm leading-tight">
              <span className="truncate font-medium">{fullName || user?.email}</span>
              <span className="truncate text-xs text-muted-foreground">{user?.email}</span>
            </div>
            <ChevronsUpDownIcon className="ml-auto" />
          </DropdownMenuTrigger>
          <DropdownMenuContent side="top" className="min-w-56">
            {children && (
              <>
                {children}
                <DropdownMenuSeparator />
              </>
            )}
            <DropdownMenuItem onClick={() => logout.mutate()} disabled={logout.isPending}>
              <LogOutIcon />
              Log out
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </SidebarMenuItem>
    </SidebarMenu>
  )
}
