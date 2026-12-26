import { clearSession, getToken } from './authStore'
import { apiUrl } from './backend'

export interface SseMessage {
  event: string
  data: string
}

/**
 * Turns the raw text of a Server-Sent Events stream into messages. The format is plain lines:
 *     event: order-changed
 *     data: {"orderId":5,"status":"READY"}
 *     (blank line = "that message is complete")
 * Lines starting with ":" are comments (the server's heartbeat) and are ignored.
 * Network chunks can end in the middle of a line, so we keep the unfinished part for next time.
 */
export function createSseParser(onMessage: (m: SseMessage) => void): (chunk: string) => void {
  let buffer = ''
  let event = 'message'
  let data: string[] = []

  return (chunk: string) => {
    buffer += chunk.replace(/\r\n?/g, '\n')
    let newline: number
    while ((newline = buffer.indexOf('\n')) >= 0) {
      const line = buffer.slice(0, newline)
      buffer = buffer.slice(newline + 1)

      if (line === '') {
        if (data.length > 0) onMessage({ event, data: data.join('\n') })
        event = 'message'
        data = []
      } else if (line.startsWith(':')) {
        // comment / heartbeat
      } else {
        const colon = line.indexOf(':')
        const field = colon === -1 ? line : line.slice(0, colon)
        let value = colon === -1 ? '' : line.slice(colon + 1)
        if (value.startsWith(' ')) value = value.slice(1)
        if (field === 'event') event = value
        else if (field === 'data') data.push(value)
      }
    }
  }
}

export interface StreamHandlers {
  onMessage: (m: SseMessage) => void
  onOpen?: () => void
  onClose?: () => void
}

const sleep = (ms: number) => new Promise((r) => setTimeout(r, ms))

/**
 * Opens a live stream and keeps it open, reconnecting with growing pauses (1 s, 2 s, 4 s ... up to 15 s)
 * if the connection drops. Returns a function that stops it.
 *
 * WHY NOT the browser's built-in EventSource? It cannot send an "Authorization" header, and our login
 * token travels in that header. So we use fetch() and read the response as a stream instead.
 */
export function openEventStream(url: string, handlers: StreamHandlers): () => void {
  let stopped = false
  let controller: AbortController | null = null

  async function run() {
    let attempt = 0
    while (!stopped) {
      try {
        controller = new AbortController()
        const token = getToken()
        const res = await fetch(apiUrl(url), {
          headers: { Accept: 'text/event-stream', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
          signal: controller.signal,
        })
        if (res.status === 401) clearSession() // token expired: the UI will show "log in"
        if (res.status === 401 || res.status === 403 || res.status === 404) {
          handlers.onClose?.()
          return // permanent problem: do not hammer the server
        }
        if (!res.ok || !res.body) throw new Error(`stream failed: HTTP ${res.status}`)

        attempt = 0
        handlers.onOpen?.()
        const reader = res.body.getReader()
        const decoder = new TextDecoder()
        const parse = createSseParser(handlers.onMessage)
        for (;;) {
          const { done, value } = await reader.read()
          if (done) break
          parse(decoder.decode(value, { stream: true }))
        }
      } catch {
        if (stopped) return
      }
      handlers.onClose?.()
      if (stopped) return
      await sleep(Math.min(1000 * 2 ** attempt, 15000))
      attempt++
    }
  }

  void run()
  return () => {
    stopped = true
    controller?.abort()
  }
}
