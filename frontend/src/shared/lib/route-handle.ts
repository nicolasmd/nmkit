import { useMatches } from "react-router"

/** Route `handle` of a page inside a layout: the title shown in the header. */
export interface PageHandle {
  title: string
}

export const page = (title: string): PageHandle => ({ title })

/** Title of the deepest matched route that declares one. */
export function usePageTitle(): string | undefined {
  const matches = useMatches()
  for (let index = matches.length - 1; index >= 0; index--) {
    const handle = matches[index].handle as Partial<PageHandle> | undefined
    if (handle?.title) return handle.title
  }
  return undefined
}
