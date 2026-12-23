import type { MenuItem } from '../lib/types'
import ItemCard from './ItemCard'

export default function ItemGrid({ items }: { items: MenuItem[] }) {
  return (
    <ul className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {items.map((item) => (
        <li key={item.id} className="flex">
          <div className="flex-1">
            <ItemCard item={item} />
          </div>
        </li>
      ))}
    </ul>
  )
}
