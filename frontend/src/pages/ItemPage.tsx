import { useEffect } from 'react'
import { Link, useParams } from 'react-router-dom'
import AddToCartButton from '../components/AddToCartButton'
import StatusMessage from '../components/StatusMessage'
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
        <article id="item-detail" className="max-w-xl">
          <p className="text-sm">
            <Link to={`/category/${item.categorySlug}`} className="text-orange-700 hover:underline">
              ← {item.categoryName}
            </Link>
          </p>
          <h1 className="mt-2 text-3xl font-bold">{item.name}</h1>
          <p className="mt-2 text-gray-700">{item.description}</p>
          {item.vegetarian && <p className="mt-2 text-sm font-medium text-green-700">🌱 Vegetarian</p>}
          <p className="mt-4 text-2xl font-semibold">{formatPrice(item.price)}</p>
          <div className="mt-4">
            <AddToCartButton item={item} />
          </div>
        </article>
      )}
    </div>
  )
}
