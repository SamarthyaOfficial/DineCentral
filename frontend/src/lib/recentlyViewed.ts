// "Recently viewed" lives in the browser's localStorage (per device, no account needed).
const KEY = 'dinecentral.recentlyViewed'
const MAX = 6

export interface RecentItem {
  id: number
  name: string
  categorySlug: string
}

export function getRecentlyViewed(): RecentItem[] {
  try {
    const raw = localStorage.getItem(KEY)
    return raw ? (JSON.parse(raw) as RecentItem[]) : []
  } catch {
    return []
  }
}

/** Most recent first, no duplicates, capped at MAX. */
export function pushRecentlyViewed(item: RecentItem): void {
  const next = [item, ...getRecentlyViewed().filter((i) => i.id !== item.id)].slice(0, MAX)
  localStorage.setItem(KEY, JSON.stringify(next))
}
