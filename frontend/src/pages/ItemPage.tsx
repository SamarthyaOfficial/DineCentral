import { useEffect } from 'react'
import { Link, useParams } from 'react-router-dom'
import AddToCartButton from '../components/AddToCartButton'
import DishImage from '../components/DishImage'
import StatusMessage from '../components/StatusMessage'
import VegMark from '../components/VegMark'
import { fetchItem } from '../lib/api'
import { formatPrice } from '../lib/money'
import { pushRecentlyViewed } from '../lib/recentlyViewed'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

export default function ItemPage() {
  const { id } = useParams()
  const itemId = Number(id)
  const { data: item, loading, error } = useApi(() => fetchItem(itemId), `item:${id}`)

  useEffect(() => {
    if (!item) return
    pushRecentlyViewed({ id: item.id, name: item.name, categorySlug: item.categorySlug })
    track('view_item', { item_id: item.id, category: item.categorySlug, price: item.price })
  }, [item])

  return (
    <div>
      <StatusMessage loading={loading} error={error} />
      {item && (
        <article id="item-detail">
          <p className="text-sm">
            <Link to={`/category/${item.categorySlug}`} className="text-orange-700 hover:underline">
              ← {item.categoryName}
            </Link>
          </p>
          <div className="mt-3 grid gap-6 md:grid-cols-2">
            <div className="card-3d rounded-xl border border-gray-200 p-3">
              <DishImage item={item} size="hero" />
            </div>
            <div>
              <h1 className="flex items-center gap-3 text-3xl font-bold">
                <VegMark veg={item.vegetarian} />
                {item.name}
              </h1>
              <p className="mt-1 text-sm text-gray-600">{item.vegetarian ? 'Vegetarian' : 'Contains meat or fish'}</p>
              <p id="item-details" className="mt-4 text-lg leading-relaxed">{item.details ?? item.description}</p>
              {item.tasteTags.length > 0 && (
                <ul id="taste-tags" aria-label="Taste" className="mt-3 flex flex-wrap gap-2">
                  {item.tasteTags.map((t) => (
                    <li key={t} className="rounded-full border border-gray-300 px-2 py-0.5 text-xs text-gray-600">{t}</li>
                  ))}
                </ul>
              )}
              <p className="mt-6 text-3xl font-semibold">{formatPrice(item.price)}</p>
              <div className="mt-4">
                <AddToCartButton item={item} />
              </div>
            </div>
          </div>
        </article>
      )}
    </div>
  )
}
