import { useCallback, useEffect, useState } from 'react'
import { useLiveRefresh } from './useLiveRefresh'

interface State<T> {
  data: T | null
  error: string | null
}

/**
 * Loads data AND keeps it fresh: fetches once, then again whenever the live stream says something
 * changed (or after you call `refresh()`, e.g. right after a button tap).
 *
 *  - `key`       changes when the question changes (another branch, another order): triggers a reload.
 *  - `streamUrl` the live stream to follow; may be a function of the current data (e.g. stop following
 *                an order once it is finished); null = do not stream.
 *
 * Old data stays on screen while a refresh is in flight (no flicker), unlike a plain "loading" state.
 */
export function useLiveData<T>(
  loader: () => Promise<T>,
  key: string,
  streamUrl: string | null | ((data: T | null) => string | null),
  onChat?: (e: { orderId: number; senderRole: string }) => void,
): { data: T | null; error: string | null; connected: boolean; refresh: () => void } {
  const [state, setState] = useState<State<T>>({ data: null, error: null })
  const [tick, setTick] = useState(0)
  const refresh = useCallback(() => setTick((t) => t + 1), [])

  useEffect(() => {
    let cancelled = false
    loader()
      .then((data) => !cancelled && setState({ data, error: null }))
      .catch((e: Error) => !cancelled && setState((s) => ({ ...s, error: e.message })))
    return () => {
      cancelled = true
    }
    // `key` and `tick` are our explicit triggers; the loader closes over the same inputs.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key, tick])

  const url = typeof streamUrl === 'function' ? streamUrl(state.data) : streamUrl
  const connected = useLiveRefresh(url, refresh, onChat)
  return { ...state, connected, refresh }
}
