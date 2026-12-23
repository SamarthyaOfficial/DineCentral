import { Link } from 'react-router-dom'
import { formatPrice } from '../lib/money'
import type { MenuItem } from '../lib/types'
import AddToCartButton from './AddToCartButton'

export default function ItemCard({ item }: { item: MenuItem }) {
  return (
    <article
      id={`item-${item.id}`}
      data-track="item-card"
      className="flex flex-col justify-between rounded-lg border border-gray-200 p-4"
    >
      <div>
        <h3 className="font-semibold">
          {/* A real link to a real route, not a click handler on a div */}
          <Link to={`/items/${item.id}`} data-track="item-link" className="hover:underline">
            {item.name}
          </Link>
        </h3>
        <p className="mt-1 text-sm text-gray-600">{item.description}</p>
        {item.vegetarian && (
          <p className="mt-1 text-xs font-medium text-green-700">🌱 Vegetarian</p>
        )}
      </div>
      <div className="mt-3 flex items-center justify-between">
        <span className="font-medium">{formatPrice(item.price)}</span>
        <AddToCartButton item={item} />
      </div>
    </article>
  )
}
