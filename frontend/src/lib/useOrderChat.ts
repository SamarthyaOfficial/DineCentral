import { useCallback, useEffect, useRef, useState } from 'react'
import { getToken } from './authStore'
import { applyFrame, initialChatState, parseFrame, reconnectDelay, type ChatState } from './chatLogic'

const PING_MS = 25_000

/**
 * Connects to the order's chat over a WebSocket and keeps it connected.
 *
 *  1. open the socket, then send {"type":"join", orderId, token} (the server needs this to know who we are)
 *  2. the server answers with the whole conversation so far, then pushes each new message
 *  3. if the connection drops we reconnect with growing pauses and join again (which re-sends the history)
 *  4. if the server REFUSES the join (no access, expired login), we stop: retrying would never help
 *
 * Pass orderId = null to stay disconnected (for example while a panel is closed).
 */
export function useOrderChat(orderId: number | null): {
  state: ChatState
  connected: boolean
  send: (body: string) => boolean
} {
  const [state, setState] = useState<ChatState>(initialChatState)
  const [connected, setConnected] = useState(false)
  const socketRef = useRef<WebSocket | null>(null)

  useEffect(() => {
    if (orderId === null) return
    let stopped = false
    let attempt = 0
    let reconnectTimer: ReturnType<typeof setTimeout> | undefined
    let pingTimer: ReturnType<typeof setInterval> | undefined

    const connect = () => {
      const scheme = window.location.protocol === 'https:' ? 'wss' : 'ws'
      const socket = new WebSocket(`${scheme}://${window.location.host}/ws/chat`)
      socketRef.current = socket
      let joined = false
      let refused = false

      socket.onopen = () => {
        socket.send(JSON.stringify({ type: 'join', orderId, token: getToken() ?? '' }))
        pingTimer = setInterval(() => socket.readyState === WebSocket.OPEN && socket.send('{"type":"ping"}'), PING_MS)
      }
      socket.onmessage = (event) => {
        const frame = parseFrame(String(event.data))
        if (!frame) return
        if (frame.type === 'joined') {
          joined = true
          attempt = 0
          setConnected(true)
        }
        if (frame.type === 'error' && !joined) refused = true
        setState((s) => applyFrame(s, frame))
      }
      socket.onclose = () => {
        clearInterval(pingTimer)
        setConnected(false)
        setState((s) => ({ ...s, joined: false, presence: null }))
        if (stopped || refused) return
        reconnectTimer = setTimeout(connect, reconnectDelay(attempt++))
      }
    }
    connect()

    return () => {
      stopped = true
      clearTimeout(reconnectTimer)
      clearInterval(pingTimer)
      socketRef.current?.close()
      socketRef.current = null
      setConnected(false)
    }
  }, [orderId])

  const send = useCallback((body: string): boolean => {
    const socket = socketRef.current
    if (!socket || socket.readyState !== WebSocket.OPEN) return false
    socket.send(JSON.stringify({ type: 'message', body }))
    return true
  }, [])

  return { state, connected, send }
}
