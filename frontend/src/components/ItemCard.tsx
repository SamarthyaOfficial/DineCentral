import { Link } from 'react-router-dom'
import { formatPrice } from '../lib/money'
import type { MenuItem } from '../lib/types'
import AddToCartButton from './AddToCartButton'
import DishImage from './DishImage'
import VegMark from './VegMark'

export default function ItemCard({ item, reasons }: { item: MenuItem; reasons?: string[] }) {
  return (
    <article
      id={`item-${item.id}`}
      data-track="item-card"
      className="card-3d flex h-full gap-3 rounded-lg border border-gray-200 p-4"
    >
      {/* The photo is a second link to the same page; hidden from keyboards and screen readers so the title link is the one real link. */}
      <Link to={`/items/${item.id}`} tabIndex={-1} aria-hidden="true" data-track="item-photo">
        <DishImage item={item} size="thumb" />
      </Link>
      <div className="flex min-w-0 flex-1 flex-col justify-between">
        <div>
          <h3 className="flex items-start gap-2 font-semibold">
            <span className="mt-1"><VegMark veg={item.vegetarian} /></span>
            {/* A real link to a real route, not a click handler on a div */}
            <Link to={`/items/${item.id}`} data-track="item-link" className="hover:underline">
              {item.name}
            </Link>
          </h3>
          <p className="mt-1 line-clamp-2 text-sm text-gray-600">{item.description}</p>
          {reasons && reasons.length > 0 && (
            <p className="mt-1 text-xs text-orange-700" data-track="match-reason">
              <span className="sr-only">Matched because it is </span>
              Matched: {reasons.join(' · ')}
            </p>
          )}
        </div>
        <div className="mt-3 flex items-center justify-between gap-2">
          <span className="font-medium">{formatPrice(item.price)}</span>
          <AddToCartButton item={item} />
        </div>
      </div>
    </article>
  )
}
