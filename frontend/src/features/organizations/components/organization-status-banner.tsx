import { ClockIcon } from "lucide-react"

import { Banner } from "@/shared/components/banner"

import { useActiveOrganization } from "../active-organization"

/** Tells the members of an organization awaiting activation that some features are unavailable. */
export function OrganizationStatusBanner() {
  const organization = useActiveOrganization()

  if (organization.status !== "INACTIVE") return null

  return (
    <Banner icon={<ClockIcon />}>
      <span>
        <span className="font-medium">{organization.name}</span> is awaiting activation. Some
        features stay unavailable until then.
      </span>
    </Banner>
  )
}
