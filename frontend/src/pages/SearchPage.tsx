import { useEffect } from 'react'
import { useSearchParams } from 'react-router-dom'
import DietToggle from '../components/DietToggle'
import ItemGrid from '../components/ItemGrid'
import StatusMessage from '../components/StatusMessage'
import { useDiet } from '../diet/DietProvider'
import { fetchItems } from '../lib/api'
import { dietParam } from '../lib/diet'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

export default function SearchPage() {
  const [params] = useSearchParams() // reads ?q=... from the URL
  const q = params.get('q')?.trim() ?? ''
  const { diet } = useDiet()
  const { data, loading, error } = useApi(() => fetchItems({ q, diet: dietParam(diet) }), `search:${q}:${diet}`)

  useEffect(() => {
    // Fire once the results are known, so we can report how many there were.
    if (q && data) track('search', { query: q, results: data.length })
  }, [q, data])

  return (
    <div>
      <h1 className="text-2xl font-bold">{q ? `Results for “${q}”` : 'Search'}</h1>
      <div className="mt-3">
        <DietToggle />
      </div>
      <StatusMessage loading={loading} error={error} />
      {data && data.length === 0 && (
        <p id="no-results" className="mt-4 text-gray-600">
          No dishes match “{q}”. Try a different word, like “chicken” or “chocolate”.
        </p>
      )}
      {data && <ItemGrid items={data} />}
    </div>
  )
}
