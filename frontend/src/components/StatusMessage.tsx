import { useEffect, useState } from 'react'

/** Free hosting puts the server to sleep when idle; after this long we say so instead of just "Loading". */
const SLOW_MS = 4000

/** Consistent loading / error display used by every page that fetches data. */
export default function StatusMessage({ loading, error }: { loading: boolean; error: string | null }) {
  const [slow, setSlow] = useState(false)
  useEffect(() => {
    if (!loading) return
    const timer = setTimeout(() => setSlow(true), SLOW_MS)
    return () => {
      clearTimeout(timer)
      setSlow(false)
    }
  }, [loading])

  if (error) {
    return (
      <p role="alert" className="rounded-lg bg-red-50 p-3 text-red-700">
        Something went wrong: {error}
      </p>
    )
  }
  if (loading) {
    return (
      <p role="status" className="text-gray-500">
        {slow ? 'Waking up the kitchen… the first visit after a quiet spell can take a minute or two.' : 'Loading…'}
      </p>
    )
  }
  return null
}
