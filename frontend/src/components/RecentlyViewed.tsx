import { useState } from 'react'
import { Link } from 'react-router-dom'
import { getRecentlyViewed } from '../lib/recentlyViewed'

export default function RecentlyViewed() {
  // Read once when the component first appears.
  const [items] = useState(getRecentlyViewed)

  return (
    <section
      id="recently-viewed"
      data-track="recently-viewed"
      aria-labelledby="recently-viewed-heading"
      className="mt-10"
    >
      <h2 id="recently-viewed-heading" className="text-xl font-semibold">
        Recently viewed
      </h2>
      {items.length === 0 ? (
        <p className="mt-2 text-gray-500">Dishes you look at will show up here.</p>
      ) : (
        <ul className="mt-3 flex flex-wrap gap-2">
          {items.map((i) => (
            <li key={i.id}>
              <Link
                to={`/items/${i.id}`}
                data-track="recently-viewed-item"
                className="block rounded-full border border-gray-300 px-3 py-1 text-sm hover:bg-gray-50"
              >
                {i.name}
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
