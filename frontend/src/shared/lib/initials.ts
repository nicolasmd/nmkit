/** Up to two letters for an avatar: "Jane Doe" → "JD", falling back to the email. */
export function initials(firstName?: string, lastName?: string, email?: string): string {
  const fromName = `${firstName?.trim()[0] ?? ""}${lastName?.trim()[0] ?? ""}`
  return (fromName || email?.[0] || "?").toUpperCase()
}
