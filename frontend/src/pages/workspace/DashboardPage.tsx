import { useMe } from "@/features/auth"
import { useActiveOrganization } from "@/features/organizations"

import { PageHeader } from "@/shared/components/page-header"
import { Card, CardDescription, CardHeader, CardTitle } from "@/shared/ui/card"

/** Overview of the current organization. Placeholder cards until real content exists. */
export function DashboardPage() {
  const { data: user } = useMe()
  const organization = useActiveOrganization()

  return (
    <>
      <PageHeader
        title={`Welcome${user?.firstName ? `, ${user.firstName}` : ""}`}
        description={`Here is what's happening in ${organization.name ?? "your organization"}.`}
      />
      <div className="grid gap-4 md:grid-cols-3">
        {["Activity", "Usage", "Team"].map((title) => (
          <Card key={title} className="min-h-32">
            <CardHeader>
              <CardTitle>{title}</CardTitle>
              <CardDescription>Coming soon.</CardDescription>
            </CardHeader>
          </Card>
        ))}
      </div>
    </>
  )
}
