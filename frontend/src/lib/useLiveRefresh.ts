import { useEffect, useRef, useState } from 'react'
import { openEventStream } from './sse'

/**
 * Keeps a screen up to date: opens the live stream at `url` and calls `refresh` whenever the server
 * says something changed, and also each time the connection (re)opens, so a missed message can never
 * leave the screen stale. Pass url = null to stay disconnected. Returns whether the stream is live.
 */
export function useLiveRefresh(url: string | null, refresh: () => void): boolean {
  const [connected, setConnected] = useState(false)
  const refreshRef = useRef(refresh) // always call the latest `refresh` without reopening the stream
  useEffect(() => {
    refreshRef.current = refresh
  })

  useEffect(() => {
    if (!url) return
    const stop = openEventStream(url, {
      onOpen: () => {
        setConnected(true)
        refreshRef.current()
      },
      onClose: () => setConnected(false),
      onMessage: (m) => {
        if (m.event === 'order-changed') refreshRef.current()
      },
    })
    return () => {
      stop()
      setConnected(false)
    }
  }, [url])

  return connected
}
