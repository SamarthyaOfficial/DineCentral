// These interfaces mirror the backend DTOs (CategoryDto, MenuItemDto, BranchDto).
// If the backend shape changes, TypeScript will point at every place that breaks.
export interface Category {
  id: number
  slug: string
  name: string
  emoji: string
}

export interface MenuItem {
  id: number
  name: string
  description: string
  price: number // dollars, e.g. 9.5. Display only; the SERVER recalculates real totals later.
  vegetarian: boolean
  categorySlug: string
  categoryName: string
}

export interface Branch {
  id: number
  name: string
  address: string
  phone: string | null // `string | null` is a union type: it's a string OR null
}
