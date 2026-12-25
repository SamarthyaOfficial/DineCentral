import type { MenuItem } from '../lib/types'
import ItemCard from './ItemCard'

/** `reasons` (optional): why each dish matched a smart search, keyed by dish id. */
export default function ItemGrid({ items, reasons }: { items: MenuItem[]; reasons?: Record<number, string[]> }) {
  return (
    <ul className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 min-[1800px]:grid-cols-5">
      {items.map((item) => (
        <li key={item.id} className="flex">
          <div className="flex-1">
            <ItemCard item={item} reasons={reasons?.[item.id]} />
          </div>
        </li>
      ))}
    </ul>
  )
}
