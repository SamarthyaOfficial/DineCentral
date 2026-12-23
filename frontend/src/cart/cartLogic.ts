// PURE cart logic: plain functions, no React, no browser APIs. That makes them trivial to
// unit test. (Phase 2 note: the server will recompute totals from DB prices; this total is
// only for display.)

export interface CartLine {
  itemId: number
  name: string
  price: number // dollars
  categorySlug: string
  quantity: number
}

export const MAX_QUANTITY = 20

// Money in integer cents avoids floating-point drift (0.1 + 0.2 !== 0.3 in JavaScript).
const toCents = (dollars: number) => Math.round(dollars * 100)

export function addLine(lines: CartLine[], line: Omit<CartLine, 'quantity'>, qty = 1): CartLine[] {
  const existing = lines.find((l) => l.itemId === line.itemId)
  if (!existing) {
    return [...lines, { ...line, quantity: Math.min(qty, MAX_QUANTITY) }]
  }
  return lines.map((l) =>
    l.itemId === line.itemId ? { ...l, quantity: Math.min(l.quantity + qty, MAX_QUANTITY) } : l,
  )
}

export function removeLine(lines: CartLine[], itemId: number): CartLine[] {
  return lines.filter((l) => l.itemId !== itemId)
}

/** Setting quantity to 0 or less removes the line. */
export function setQuantity(lines: CartLine[], itemId: number, quantity: number): CartLine[] {
  if (quantity <= 0) return removeLine(lines, itemId)
  return lines.map((l) =>
    l.itemId === itemId ? { ...l, quantity: Math.min(quantity, MAX_QUANTITY) } : l,
  )
}

export function totalInCents(lines: CartLine[]): number {
  return lines.reduce((sum, l) => sum + toCents(l.price) * l.quantity, 0)
}

export const totalInDollars = (lines: CartLine[]): number => totalInCents(lines) / 100

export const itemCount = (lines: CartLine[]): number =>
  lines.reduce((sum, l) => sum + l.quantity, 0)
