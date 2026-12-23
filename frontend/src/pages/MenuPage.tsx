import { useEffect } from 'react'
import { Link, useParams } from 'react-router-dom'
import ItemGrid from '../components/ItemGrid'
import StatusMessage from '../components/StatusMessage'
import { fetchCategories, fetchItems } from '../lib/api'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

/** Serves both /menu (everything) and /category/:slug (one category). */
export default function MenuPage() {
  const { slug } = useParams() // undefined on /menu
  const categories = useApi(fetchCategories, 'categories')
  const items = useApi(() => fetchItems({ category: slug }), `items:${slug ?? 'all'}`)

  useEffect(() => {
    if (slug) track('view_category', { category: slug })
  }, [slug])

  const current = categories.data?.find((c) => c.slug === slug)

  return (
    <div>
      <h1 className="text-2xl font-bold">{current ? `${current.emoji} ${current.name}` : 'Full menu'}</h1>

      <nav aria-label="Categories" className="mt-3 flex flex-wrap gap-2">
        <Link to="/menu" data-track="category-filter" className={pill(!slug)}>
          All
        </Link>
        {categories.data?.map((c) => (
          <Link
            key={c.id}
            to={`/category/${c.slug}`}
            data-track="category-filter"
            className={pill(c.slug === slug)}
          >
            {c.name}
          </Link>
        ))}
      </nav>

      <StatusMessage loading={items.loading} error={items.error} />
      {items.data && <ItemGrid items={items.data} />}
    </div>
  )
}

const pill = (active: boolean) =>
  `rounded-full border px-3 py-1 text-sm ${active ? 'border-orange-600 bg-orange-600 text-white' : 'border-gray-300 hover:bg-gray-50'}`
