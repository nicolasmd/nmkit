import { PageHeader } from "@/shared/components/page-header"
import { Card, CardDescription, CardHeader, CardTitle } from "@/shared/ui/card"

/** Sections of the platform space, each backed by an existing /api/admin endpoint. */
const sections = [
  { title: "Users", description: "Accounts, suspension, platform administrators." },
  { title: "Organizations", description: "Activation, suspension, members." },
  { title: "Onboarding emails", description: "The onboarding email sequence." },
  { title: "Audit log", description: "Security and administration events." },
]

/** Entry page of the platform space. Placeholder cards until the sections exist. */
export function PlatformOverviewPage() {
  return (
    <>
      <PageHeader title="Platform administration" description="Manage the whole platform." />
      <div className="grid gap-4 md:grid-cols-2">
        {sections.map(({ title, description }) => (
          <Card key={title} className="min-h-28">
            <CardHeader>
              <CardTitle>{title}</CardTitle>
              <CardDescription>{description} Coming soon.</CardDescription>
            </CardHeader>
          </Card>
        ))}
      </div>
    </>
  )
}
