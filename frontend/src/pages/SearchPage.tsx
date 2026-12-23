import { useEffect } from 'react'
import { useSearchParams } from 'react-router-dom'
import ItemGrid from '../components/ItemGrid'
import StatusMessage from '../components/StatusMessage'
import { fetchItems } from '../lib/api'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

export default function SearchPage() {
  const [params] = useSearchParams() // reads ?q=... from the URL
  const q = params.get('q')?.trim() ?? ''
  const { data, loading, error } = useApi(() => fetchItems({ q }), `search:${q}`)

  useEffect(() => {
    // Fire once the results are known, so we can report how many there were.
    if (q && data) track('search', { query: q, results: data.length })
  }, [q, data])

  return (
    <div>
      <h1 className="text-2xl font-bold">{q ? `Results for “${q}”` : 'Search'}</h1>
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
