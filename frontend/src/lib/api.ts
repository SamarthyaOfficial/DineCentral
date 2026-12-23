import type { Branch, Category, MenuItem } from './types'

// One small helper does the fetch + error handling for every endpoint.
// <T> is a GENERIC: a placeholder for "whatever type the caller expects back".
// getJson<Category[]>('/api/categories') returns Promise<Category[]>.
async function getJson<T>(url: string): Promise<T> {
  const res = await fetch(url)
  if (!res.ok) {
    throw new Error(res.status === 404 ? 'Not found' : `Server error (HTTP ${res.status})`)
  }
  return (await res.json()) as T
}

export const fetchCategories = () => getJson<Category[]>('/api/categories')

export interface ItemFilters {
  category?: string
  q?: string
}

export function fetchItems(filters: ItemFilters = {}): Promise<MenuItem[]> {
  const params = new URLSearchParams() // builds ?category=pizza&q=chicken and escapes safely
  if (filters.category) params.set('category', filters.category)
  if (filters.q) params.set('q', filters.q)
  const qs = params.toString()
  return getJson<MenuItem[]>(`/api/menu-items${qs ? `?${qs}` : ''}`)
}

export const fetchItem = (id: number) => getJson<MenuItem>(`/api/menu-items/${id}`)

export const fetchBranches = () => getJson<Branch[]>('/api/branches')
