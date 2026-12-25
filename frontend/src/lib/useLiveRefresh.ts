import { useEffect, useRef, useState } from 'react'
import { openEventStream } from './sse'

/**
 * Keeps a screen up to date: opens the live stream at `url` and calls `refresh` whenever the server
 * says something changed, and also each time the connection (re)opens, so a missed message can never
 * leave the screen stale. Pass url = null to stay disconnected. Returns whether the stream is live.
 */
export function useLiveRefresh(
  url: string | null,
  refresh: () => void,
  onChat?: (e: { orderId: number; senderRole: string }) => void,
): boolean {
  const [connected, setConnected] = useState(false)
  const refreshRef = useRef(refresh) // always call the latest `refresh` without reopening the stream
  const chatRef = useRef(onChat)
  useEffect(() => {
    refreshRef.current = refresh
    chatRef.current = onChat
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
        if (m.event === 'chat-message' && chatRef.current) {
          try {
            chatRef.current(JSON.parse(m.data))
          } catch {
            // a malformed event is ignored
          }
        }
      },
    })
    return () => {
      stop()
      setConnected(false)
    }
  }, [url])

  return connected
}
