import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import {
  addLine,
  itemCount,
  removeLine,
  setQuantity,
  totalInDollars,
  type CartLine,
} from './cartLogic'

const STORAGE_KEY = 'dinecentral.cart'

interface CartApi {
  lines: CartLine[]
  count: number
  total: number
  add: (line: Omit<CartLine, 'quantity'>, qty?: number) => void
  remove: (itemId: number) => void
  setQty: (itemId: number, quantity: number) => void
  clear: () => void
}

// Context = a way to share data with every component below the provider, without passing
// props through each level ("prop drilling"). The cart is needed in the header, item cards
// and the cart page, so context fits.
const CartContext = createContext<CartApi | null>(null)

function loadLines(): CartLine[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    return raw ? (JSON.parse(raw) as CartLine[]) : []
  } catch {
    return [] // corrupted storage should never crash the app
  }
}

export function CartProvider({ children }: { children: ReactNode }) {
  // Passing a function to useState = "compute the initial value once", not on every render.
  const [lines, setLines] = useState<CartLine[]>(loadLines)

  // Persist on every change so a page refresh keeps the cart.
  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(lines))
  }, [lines])

  const api = useMemo<CartApi>(
    () => ({
      lines,
      count: itemCount(lines),
      total: totalInDollars(lines),
      add: (line, qty) => setLines((prev) => addLine(prev, line, qty)),
      remove: (itemId) => setLines((prev) => removeLine(prev, itemId)),
      setQty: (itemId, quantity) => setLines((prev) => setQuantity(prev, itemId, quantity)),
      clear: () => setLines([]),
    }),
    [lines],
  )

  return <CartContext.Provider value={api}>{children}</CartContext.Provider>
}

// A custom hook: components call useCart() instead of touching the context directly.
// eslint-disable-next-line react-refresh/only-export-components
export function useCart(): CartApi {
  const ctx = useContext(CartContext)
  if (!ctx) throw new Error('useCart must be used inside <CartProvider>')
  return ctx
}
