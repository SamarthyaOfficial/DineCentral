import { useEffect, useRef, useState } from 'react'
import { loadSession } from '../lib/authStore'
import { authorLabel, countUnread } from '../lib/chatLogic'
import { useOrderChat } from '../lib/useOrderChat'
import { formatDateTime } from '../lib/format'

const MAX = 300

/** One-tap messages for customers (the most common requests). They fill the box; the customer can still edit. */
const QUICK_REPLIES = ['Please make it less spicy', 'No onions, please', 'I have a nut allergy', 'Less salt, please']

/**
 * The customer <-> kitchen chat for one order, over a WebSocket.
 *  - viewer "customer": talking to the kitchen about their own order
 *  - viewer "staff":    kitchen / counter / manager talking to the customer
 * The panel can be collapsed; while the order is cooking an unread badge shows new messages.
 * `connectWhenClosed`: the customer page keeps listening in the background (so the badge works); kitchen
 * cards only connect when opened, to avoid one connection per card.
 */
export default function OrderChat({
  orderId,
  viewer,
  connectWhenClosed = false,
  defaultOpen = false,
  onOpen,
}: {
  orderId: number
  viewer: 'customer' | 'staff'
  connectWhenClosed?: boolean
  defaultOpen?: boolean
  onOpen?: () => void
}) {
  const [open, setOpen] = useState(defaultOpen)
  const [draft, setDraft] = useState('')
  const [seenUpTo, setSeenUpTo] = useState(0)
  const { state, connected, send } = useOrderChat(open || connectWhenClosed ? orderId : null)
  const listRef = useRef<HTMLUListElement>(null)
  const me = loadSession()?.user.id ?? 0
  const online = state.presence && (viewer === 'customer' ? state.presence.restaurantOnline : state.presence.customerOnline)

  const lastId = state.messages.length ? state.messages[state.messages.length - 1].id : 0
  useEffect(() => {
    const list = listRef.current
    if (open && list) list.scrollTop = list.scrollHeight
  }, [open, lastId])

  const unread = open ? 0 : countUnread(state.messages, me, seenUpTo)
  const tooLong = draft.length > MAX
  const canType = state.canSend && connected

  function submit(e: React.FormEvent) {
    e.preventDefault()
    const body = draft.trim()
    if (!body || tooLong || !canType) return
    if (send(body)) setDraft('')
  }

  return (
    <section id={`chat-${orderId}`} aria-label={`Chat about order ${orderId}`} className="mt-3 rounded-lg border border-gray-200">
      <button
        type="button"
        id={`chat-toggle-${orderId}`}
        aria-expanded={open}
        onClick={() => {
          // Closing the panel marks everything so far as read; opening clears the unread badge (it only counts while closed).
          if (open) setSeenUpTo(lastId)
          else onOpen?.()
          setOpen(!open)
        }}
        className="flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-sm font-medium hover:bg-gray-50"
      >
        <span>
          💬 {viewer === 'customer' ? 'Message the kitchen' : 'Chat with customer'}
          {state.presence && (
            <span id={`chat-presence-${orderId}`} className="ml-2 text-xs font-normal text-gray-600">
              <span aria-hidden="true" className={`mr-1 inline-block h-2 w-2 rounded-full ${online ? 'bg-green-500' : 'bg-gray-300'}`} />
              {viewer === 'customer' ? 'Kitchen' : 'Customer'} {online ? 'online' : 'offline'}
            </span>
          )}
          {unread > 0 && (
            <span id={`chat-unread-${orderId}`} className="ml-2 rounded-full bg-orange-600 px-2 py-0.5 text-xs text-white">
              {unread} new<span className="sr-only"> messages</span>
            </span>
          )}
        </span>
        <span aria-hidden="true">{open ? '▾' : '▸'}</span>
      </button>

      {open && (
        <div className="border-t border-gray-200 p-3">
          {!connected && !state.error && <p className="text-xs text-gray-500">Connecting…</p>}
          {state.error && (
            <p role="alert" className="mb-2 rounded bg-red-50 p-2 text-sm text-red-700">{state.error}</p>
          )}

          <ul ref={listRef} role="log" aria-live="polite" aria-label="Messages" className="max-h-60 space-y-2 overflow-y-auto">
            {state.messages.length === 0 && state.joined && (
              <li className="text-sm text-gray-500">
                {viewer === 'customer' ? 'Need a change? Tell the kitchen here.' : 'No messages yet.'}
              </li>
            )}
            {state.messages.map((m) => {
              const theirs = m.senderId !== me
              return (
                <li key={m.id} className={`flex ${theirs ? 'justify-start' : 'justify-end'}`}>
                  <div className={`max-w-[85%] rounded-lg px-3 py-2 text-sm ${theirs ? 'border border-gray-300 bg-gray-100 text-gray-800' : 'bg-orange-600 text-white'}`}>
                    <p className="text-xs font-semibold opacity-80">
                      {authorLabel(m, me)} · {formatDateTime(m.createdAt)}
                    </p>
                    <p className="whitespace-pre-wrap break-words">{m.body}</p>
                  </div>
                </li>
              )
            })}
          </ul>

          {state.joined && !state.canSend && (
            <p id={`chat-closed-${orderId}`} className="mt-2 text-xs text-gray-500">This order is finished, so the chat is closed.</p>
          )}

          {state.canSend && viewer === 'customer' && (
            <div className="mt-2 flex flex-wrap gap-1">
              {QUICK_REPLIES.map((q) => (
                <button key={q} type="button" onClick={() => setDraft(q)}
                  className="rounded-full border border-gray-300 px-2 py-0.5 text-xs hover:bg-gray-50">
                  {q}
                </button>
              ))}
            </div>
          )}

          <form onSubmit={submit} className="mt-2 flex gap-2">
            <label htmlFor={`chat-input-${orderId}`} className="sr-only">Your message</label>
            <input
              id={`chat-input-${orderId}`}
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              disabled={!canType}
              maxLength={MAX + 50}
              autoComplete="off"
              placeholder={canType ? 'Type a message…' : 'Chat unavailable'}
              className="min-w-0 flex-1 rounded-lg border border-gray-300 px-3 py-2 text-sm disabled:bg-gray-50"
            />
            <button type="submit" id={`chat-send-${orderId}`} disabled={!canType || !draft.trim() || tooLong}
              className="btn-3d rounded-lg bg-orange-600 px-4 py-2 text-sm font-medium text-white hover:bg-orange-700 disabled:opacity-60">
              Send
            </button>
          </form>
          {tooLong && <p role="alert" className="mt-1 text-xs text-red-700">Please keep it under {MAX} characters ({draft.length}).</p>}
        </div>
      )}
    </section>
  )
}
