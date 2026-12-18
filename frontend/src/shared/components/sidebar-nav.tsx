import type { LucideIcon } from "lucide-react"
import { NavLink, useLocation } from "react-router"

import {
  SidebarGroup,
  SidebarGroupLabel,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
} from "@/shared/ui/sidebar"

export interface NavItem {
  /** Absolute path of the page. */
  to: string
  label: string
  icon: LucideIcon
  /** Active only on this exact path (for the index page of a space). */
  end?: boolean
}

/** One labelled group of sidebar links; the current page is highlighted. */
export function SidebarNav({ label, items }: { label: string; items: NavItem[] }) {
  const { pathname } = useLocation()

  return (
    <SidebarGroup>
      <SidebarGroupLabel>{label}</SidebarGroupLabel>
      <SidebarMenu>
        {items.map(({ to, label, icon: Icon, end }) => (
          <SidebarMenuItem key={to}>
            <SidebarMenuButton
              render={<NavLink to={to} end={end} />}
              isActive={end ? pathname === to : pathname === to || pathname.startsWith(`${to}/`)}
              tooltip={label}
            >
              <Icon />
              <span>{label}</span>
            </SidebarMenuButton>
          </SidebarMenuItem>
        ))}
      </SidebarMenu>
    </SidebarGroup>
  )
}
