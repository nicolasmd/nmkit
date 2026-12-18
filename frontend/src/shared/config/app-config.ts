import { GalleryVerticalEndIcon, type LucideIcon } from "lucide-react"

/**
 * Product settings of this frontend, in one place: edit this file to rebrand
 * the app or turn optional features off. Colors and fonts live in src/index.css
 * (CSS variables of the shadcn/ui theme).
 */
export interface AppConfig {
  /** Shown next to the logo and in the browser tab. */
  productName: string
  /** Mark shown in the auth pages and the sidebars. */
  logo: LucideIcon
  /** Optional features: a disabled one has neither routes nor navigation entries. */
  features: {
    /** Members page of the workspace. */
    members: boolean
    /** Platform administration space (/platform), for platform administrators. */
    platform: boolean
  }
}

export const appConfig: AppConfig = {
  productName: "AI Platform",
  logo: GalleryVerticalEndIcon,
  features: {
    members: true,
    platform: true,
  },
}

export type FeatureFlag = keyof AppConfig["features"]

export function isFeatureEnabled(flag: FeatureFlag): boolean {
  return appConfig.features[flag]
}
