import type { ChatMessage } from './types'

/** What the chat screen knows. Pure data, so the rules below are easy to test without a browser. */
export interface ChatState {
  messages: ChatMessage[]
  /** May the person type? False once the order is handed over (read-only). */
  canSend: boolean
  /** True after the server accepted our "join" on the current connection. */
  joined: boolean
  error: string | null
}

export const initialChatState: ChatState = { messages: [], canSend: false, joined: false, error: null }

/** The frames the server sends over the WebSocket (see ChatWebSocketHandler on the backend). */
export type ServerFrame =
  | { type: 'joined'; orderId: number; canSend: boolean; messages: ChatMessage[] }
  | { type: 'message'; message: ChatMessage }
  | { type: 'status'; canSend: boolean }
  | { type: 'error'; message: string }
  | { type: 'pong' }

/** Applies one server frame to the state. Unknown shapes are ignored rather than crashing the screen. */
export function applyFrame(state: ChatState, frame: ServerFrame): ChatState {
  switch (frame.type) {
    case 'joined':
      // A fresh join carries the whole conversation, so it REPLACES what we had (no duplicates after a reconnect).
      return { messages: frame.messages ?? [], canSend: frame.canSend, joined: true, error: null }
    case 'message':
      if (!frame.message || state.messages.some((m) => m.id === frame.message.id)) return state
      return { ...state, messages: [...state.messages, frame.message] }
    case 'status':
      return { ...state, canSend: frame.canSend }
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

/** Messages the viewer did not write themselves, newer than the last one they saw. */
export function countUnread(messages: ChatMessage[], viewer: 'customer' | 'staff', seenUpTo: number): number {
  return messages.filter((m) => m.id > seenUpTo && isFromOtherSide(m, viewer)).length
}

export function isFromOtherSide(m: ChatMessage, viewer: 'customer' | 'staff'): boolean {
  return (m.senderRole === 'CUSTOMER') !== (viewer === 'customer')
}

const ROLE_LABEL: Record<string, string> = { KITCHEN: 'Kitchen', STAFF: 'Counter', MANAGER: 'Manager' }

/** Who to show as the author of a message, from the viewer's point of view. */
export function authorLabel(m: ChatMessage, viewer: 'customer' | 'staff'): string {
  if (!isFromOtherSide(m, viewer)) return 'You'
  return m.senderRole === 'CUSTOMER' ? m.senderName : (ROLE_LABEL[m.senderRole] ?? 'Restaurant')
}

/** Reconnect pauses grow 1 s, 2 s, 4 s ... up to 15 s. */
export const reconnectDelay = (attempt: number): number => Math.min(15_000, 1000 * 2 ** attempt)
