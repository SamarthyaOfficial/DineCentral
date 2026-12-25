import type { ChatMessage } from './types'

/** What the chat screen knows. Pure data, so the rules below are easy to test without a browser. */
export interface ChatState {
  messages: ChatMessage[]
  /** May the person type? False once the order is handed over (read-only). */
  canSend: boolean
  /** True after the server accepted our "join" on the current connection. */
  joined: boolean
  error: string | null
  /** Who is reachable right now; null until the server has said. */
  presence: { customerOnline: boolean; restaurantOnline: boolean } | null
}

export const initialChatState: ChatState = { messages: [], canSend: false, joined: false, error: null, presence: null }

/** The frames the server sends over the WebSocket (see ChatWebSocketHandler on the backend). */
export type ServerFrame =
  | { type: 'joined'; orderId: number; canSend: boolean; messages: ChatMessage[] }
  | { type: 'message'; message: ChatMessage }
  | { type: 'status'; canSend: boolean }
  | { type: 'presence'; customerOnline: boolean; restaurantOnline: boolean }
  | { type: 'error'; message: string }
  | { type: 'pong' }

/** Applies one server frame to the state. Unknown shapes are ignored rather than crashing the screen. */
export function applyFrame(state: ChatState, frame: ServerFrame): ChatState {
  switch (frame.type) {
    case 'joined':
      // A fresh join carries the whole conversation, so it REPLACES what we had (no duplicates after a reconnect).
      return { ...state, messages: frame.messages ?? [], canSend: frame.canSend, joined: true, error: null }
    case 'message':
      if (!frame.message || state.messages.some((m) => m.id === frame.message.id)) return state
      return { ...state, messages: [...state.messages, frame.message] }
    case 'status':
      return { ...state, canSend: frame.canSend }
    case 'presence':
      return { ...state, presence: { customerOnline: frame.customerOnline, restaurantOnline: frame.restaurantOnline } }
    case 'error':
      return { ...state, error: frame.message }
    default:
      return state
  }
}

export function parseFrame(raw: string): ServerFrame | null {
  try {
    const value: unknown = JSON.parse(raw)
    if (value && typeof value === 'object' && typeof (value as { type?: unknown }).type === 'string') {
      return value as ServerFrame
    }
  } catch {
    // not JSON: ignore
  }
  return null
}

/** Messages the viewer did not write themselves, newer than the last one they saw. `me` = the viewer's user id. */
export function countUnread(messages: ChatMessage[], me: number, seenUpTo: number): number {
  return messages.filter((m) => m.id > seenUpTo && m.senderId !== me).length
}

const ROLE_LABEL: Record<string, string> = { KITCHEN: 'Kitchen', STAFF: 'Counter', MANAGER: 'Manager' }

/** Who to show as the author of a message, from the viewer's point of view. */
export function authorLabel(m: ChatMessage, me: number): string {
  if (m.senderId === me) return 'You'
  return m.senderRole === 'CUSTOMER' ? m.senderName : (ROLE_LABEL[m.senderRole] ?? 'Restaurant')
}

/** Reconnect pauses grow 1 s, 2 s, 4 s ... up to 15 s. */
export const reconnectDelay = (attempt: number): number => Math.min(15_000, 1000 * 2 ** attempt)
