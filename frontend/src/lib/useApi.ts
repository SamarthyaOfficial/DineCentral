import { useEffect, useState } from 'react'

interface ApiState<T> {
  data: T | null
  error: string | null
  loading: boolean
}

interface Settled<T> {
  key: string // which request this result belongs to
  data: T | null
  error: string | null
}

/**
 * Runs `loader` whenever `key` changes and returns { data, error, loading }.
 *
 * We store the result TOGETHER with the key it belongs to. If the stored key differs from
 * the current key, the result is stale, so we report `loading` instead. This derives
 * "loading" during render, with no extra setState call inside the effect.
 *
 * The `cancelled` flag stops a slow, outdated response from overwriting a newer one
 * (e.g. the user changes category quickly). That is a classic race condition.
 */
export function useApi<T>(loader: () => Promise<T>, key: string): ApiState<T> {
  const [settled, setSettled] = useState<Settled<T> | null>(null)

  useEffect(() => {
    let cancelled = false
    loader()
      .then((data) => !cancelled && setSettled({ key, data, error: null }))
      .catch((e: Error) => !cancelled && setSettled({ key, data: null, error: e.message }))
    return () => {
      cancelled = true
    }
    // `key` is our explicit trigger; the loader closes over the same inputs.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key])

  if (!settled || settled.key !== key) return { data: null, error: null, loading: true }
  return { data: settled.data, error: settled.error, loading: false }
}
