// Public API of the access feature: platform permissions and organization permissions,
// kept apart, and the route guards that enforce them in the UI.
export {
  canManageOrganization,
  hasOrganizationRole,
  type OrganizationRole,
  requireOrganizationAccess,
} from "./organization-access"
export { hasPlatformAccess, requirePlatformAccess } from "./platform-access"
