import { describe, expect, it } from 'vitest'
import {
  addLine,
  itemCount,
  MAX_QUANTITY,
  removeLine,
  setQuantity,
  totalInCents,
  type CartLine,
} from './cartLogic'

const pizza = { itemId: 1, name: 'Margherita', price: 10.5, categorySlug: 'pizza' }
const cola = { itemId: 2, name: 'Cola', price: 2.5, categorySlug: 'drinks' }

describe('cart logic', () => {
  it('adds a new line with quantity 1', () => {
    expect(addLine([], pizza)).toEqual([{ ...pizza, quantity: 1 }])
  })

  it('increments quantity when the same item is added again', () => {
    const lines = addLine(addLine([], pizza), pizza)
    expect(lines).toHaveLength(1)
    expect(lines[0].quantity).toBe(2)
  })

  it('does not mutate the original array', () => {
    const original: CartLine[] = []
    addLine(original, pizza)
    expect(original).toEqual([])
  })

  it('caps quantity at the maximum', () => {
    const lines = addLine(addLine([], pizza, MAX_QUANTITY), pizza, 5)
    expect(lines[0].quantity).toBe(MAX_QUANTITY)
  })

  it('setting quantity to 0 removes the line', () => {
    const lines = addLine([], pizza)
    expect(setQuantity(lines, 1, 0)).toEqual([])
  })

  it('removes only the requested line', () => {
    const lines = addLine(addLine([], pizza), cola)
    expect(removeLine(lines, 1).map((l) => l.itemId)).toEqual([2])
  })

  it('totals in cents without floating-point drift', () => {
    // 0.1 + 0.2 style trap: 3 x 0.10 + 1 x 0.20 must be exactly 50 cents
    const lines: CartLine[] = [
      { itemId: 1, name: 'a', price: 0.1, categorySlug: 'x', quantity: 3 },
      { itemId: 2, name: 'b', price: 0.2, categorySlug: 'x', quantity: 1 },
    ]
    expect(totalInCents(lines)).toBe(50)
  })

  it('computes total and item count', () => {
    const lines = setQuantity(addLine(addLine([], pizza), cola), 2, 3)
    expect(totalInCents(lines)).toBe(1050 + 3 * 250)
    expect(itemCount(lines)).toBe(4)
  })
})
