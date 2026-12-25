import { Link } from 'react-router-dom'
import CategoryImage from '../components/CategoryImage'
import MoodChips from '../components/MoodChips'
import RecentlyViewed from '../components/RecentlyViewed'
import SearchBar from '../components/SearchBar'
import StatusMessage from '../components/StatusMessage'
import { fetchCategories } from '../lib/api'
import { useApi } from '../lib/useApi'

export default function HomePage() {
  const { data: categories, loading, error } = useApi(fetchCategories, 'categories')

  return (
    <div>
      <section aria-labelledby="hero-heading" className="py-6">
        <h1 id="hero-heading" className="text-3xl font-bold">
          What are you craving?
        </h1>
        <div className="mt-4 max-w-2xl">
          <SearchBar large />
          <MoodChips />
        </div>
      </section>

      <section aria-labelledby="categories-heading" className="mt-6">
        <h2 id="categories-heading" className="text-xl font-semibold">
          Browse by category
        </h2>
        <StatusMessage loading={loading} error={error} />
        <ul className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-3 xl:grid-cols-6">
          {categories?.map((c) => (
            <li key={c.id}>
              <Link
                to={`/category/${c.slug}`}
                id={`category-${c.slug}`}
                data-track="category-tile"
                className="flex items-center gap-3 card-3d rounded-lg border border-gray-200 p-4 hover:bg-orange-50"
              >
                <CategoryImage slug={c.slug} size={64} />
                <span className="font-medium">{c.name}</span>
              </Link>
            </li>
          ))}
        </ul>
      </section>

      <RecentlyViewed />
    </div>
  )
}
