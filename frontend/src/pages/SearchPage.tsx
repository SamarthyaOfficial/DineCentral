import { useEffect } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import DietToggle from '../components/DietToggle'
import ItemGrid from '../components/ItemGrid'
import StatusMessage from '../components/StatusMessage'
import { useDiet } from '../diet/DietProvider'
import { fetchItems, fetchMoodSearch } from '../lib/api'
import { dietParam } from '../lib/diet'
import type { MenuItem } from '../lib/types'
import { track } from '../lib/track'
import { useApi } from '../lib/useApi'

interface Hits {
  items: MenuItem[]
  reasons: Record<number, string[]>
}

/**
 * Two ways to search:
 *  - Smart (default): understands moods and tastes ("spicy", "chatpata", "sugar rush").
 *  - Exact words: plain text matching on dish names and descriptions, for precise lookups.
 * The mode lives in the URL (?mode=exact) so it can be linked to and survives a refresh.
 */
export default function SearchPage() {
  const [params] = useSearchParams()
  const q = params.get('q')?.trim() ?? ''
  const exact = params.get('mode') === 'exact'
  const { diet } = useDiet()

  const { data, loading, error } = useApi<Hits>(async () => {
    if (!q) return { items: [], reasons: {} }
    if (exact) return { items: await fetchItems({ q, diet: dietParam(diet) }), reasons: {} }
    const hits = await fetchMoodSearch(q, dietParam(diet))
    return {
      items: hits.map((h) => h.item),
      reasons: Object.fromEntries(hits.map((h) => [h.item.id, h.matchedTags])),
    }
  }, `search:${q}:${exact}:${diet}`)

  useEffect(() => {
    // Fire once the results are known, so we can report how many there were.
    if (q && data) track('search', { query: q, results: data.items.length })
  }, [q, data])

  const encoded = encodeURIComponent(q)
  const pill = (active: boolean) =>
    `rounded-full border px-3 py-1 text-sm ${active ? 'border-orange-600 bg-orange-600 text-white' : 'border-gray-300 hover:bg-gray-50'}`

  return (
    <div>
      <h1 className="text-2xl font-bold">{q ? `Results for “${q}”` : 'Search'}</h1>

      <div className="mt-3 flex flex-wrap items-center gap-x-6 gap-y-2">
        <nav aria-label="Search mode" className="flex gap-2">
          <Link to={`/search?q=${encoded}`} id="mode-smart" data-track="search-mode" aria-current={!exact ? 'true' : undefined} className={pill(!exact)}>
            ✨ Smart (by mood)
          </Link>
          <Link to={`/search?q=${encoded}&mode=exact`} id="mode-exact" data-track="search-mode" aria-current={exact ? 'true' : undefined} className={pill(exact)}>
            Exact words
          </Link>
        </nav>
        <DietToggle />
      </div>

      {!exact && q && (
        <p className="mt-2 text-xs text-gray-500">
          Smart search matches the feeling of your words, not just the exact text, and shows why each dish matched.
        </p>
      )}

      <StatusMessage loading={loading} error={error} />
      {error && !exact && (
        <p className="mt-2 text-sm">
          <Link to={`/search?q=${encoded}&mode=exact`} className="text-orange-700 underline">Try exact-word search instead</Link>
        </p>
      )}
      {data && data.items.length === 0 && (
        <p id="no-results" className="mt-4 text-gray-600">
          No dishes match “{q}”. {exact ? 'Try a different word, or switch to Smart search.' : 'Try describing a taste, like “spicy”, “sweet” or “refreshing”.'}
        </p>
      )}
      {data && <ItemGrid items={data.items} reasons={data.reasons} />}
    </div>
  )
}
