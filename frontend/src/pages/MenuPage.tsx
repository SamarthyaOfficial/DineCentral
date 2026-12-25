import { useEffect } from 'react'
import { Link, useParams } from 'react-router-dom'
import CategoryImage from '../components/CategoryImage'
import DietToggle from '../components/DietToggle'
import ItemGrid from '../components/ItemGrid'
import StatusMessage from '../components/StatusMessage'
import { useDiet } from '../diet/DietProvider'
import { fetchCategories, fetchItems } from '../lib/api'
import { dietParam } from '../lib/diet'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

/** Serves both /menu (everything) and /category/:slug (one category). */
export default function MenuPage() {
  const { slug } = useParams() // undefined on /menu
  const categories = useApi(fetchCategories, 'categories')
  const { diet } = useDiet()
  const items = useApi(
    () => fetchItems({ category: slug, diet: dietParam(diet) }),
    `items:${slug ?? 'all'}:${diet}`,
  )

  useEffect(() => {
    if (slug) track('view_category', { category: slug })
  }, [slug])

  const current = categories.data?.find((c) => c.slug === slug)

  return (
    <div>
      <h1 className="flex items-center gap-3 text-2xl font-bold">
        {current && <CategoryImage slug={current.slug} size={48} />}
        {current ? current.name : 'Full menu'}
      </h1>

      {/* Categories on the left, veg / non-veg on the right of the same row (it wraps under only on narrow screens). */}
      <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
      <nav aria-label="Categories" className="flex flex-wrap gap-2">
        <Link to="/menu" data-track="category-filter" className={pill(!slug)}>
          All
        </Link>
        {categories.data?.map((c) => {
          const active = c.slug === slug
          return (
            // Clicking the selected category again clears it and shows the full menu.
            <Link
              key={c.id}
              to={active ? '/menu' : `/category/${c.slug}`}
              data-track="category-filter"
              aria-current={active ? 'page' : undefined}
              title={active ? `Clear ${c.name} filter` : undefined}
              className={pill(active)}
            >
              {c.name}
              {active && <span aria-hidden="true"> ✕</span>}
              {active && <span className="sr-only"> (selected, click to clear)</span>}
            </Link>
          )
        })}
      </nav>

      <div className="ml-auto">
        <DietToggle />
      </div>
      </div>

      <StatusMessage loading={items.loading} error={items.error} />
      {items.data && items.data.length === 0 && (
        <p id="no-items" className="mt-4 text-gray-600">Nothing here matches your filter.</p>
      )}
      {items.data && <ItemGrid items={items.data} />}
    </div>
  )
}

const pill = (active: boolean) =>
  `rounded-full border px-3 py-1 text-sm ${active ? 'border-orange-600 bg-orange-600 text-white' : 'border-gray-300 hover:bg-gray-50'}`
