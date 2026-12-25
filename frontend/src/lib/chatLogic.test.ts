import { describe, expect, it } from 'vitest'
import { applyFrame, authorLabel, countUnread, initialChatState, parseFrame, reconnectDelay } from './chatLogic'
import type { ChatMessage } from './types'

const msg = (id: number, senderRole: ChatMessage['senderRole'], body = 'hi', senderName = 'Hana'): ChatMessage => ({
  id, orderId: 7, senderRole, senderName, body, createdAt: '2026-12-25T10:00:00Z',
})

describe('chat state', () => {
  it('a join replaces the history and records whether typing is allowed', () => {
    const before = { ...initialChatState, messages: [msg(1, 'CUSTOMER')] }
    const after = applyFrame(before, { type: 'joined', orderId: 7, canSend: true, messages: [msg(1, 'CUSTOMER'), msg(2, 'KITCHEN')] })
    expect(after.messages.map((m) => m.id)).toEqual([1, 2])
    expect(after.canSend).toBe(true)
    expect(after.joined).toBe(true)
  })

  it('appends new messages once, even if the same one arrives twice', () => {
    let s = applyFrame(initialChatState, { type: 'message', message: msg(1, 'CUSTOMER') })
    s = applyFrame(s, { type: 'message', message: msg(1, 'CUSTOMER') })
    s = applyFrame(s, { type: 'message', message: msg(2, 'KITCHEN') })
    expect(s.messages.map((m) => m.id)).toEqual([1, 2])
  })

  it('a status frame closes the chat', () => {
    const open = { ...initialChatState, canSend: true }
    expect(applyFrame(open, { type: 'status', canSend: false }).canSend).toBe(false)
  })

  it('keeps an error message and ignores pongs', () => {
    expect(applyFrame(initialChatState, { type: 'error', message: 'Slow down' }).error).toBe('Slow down')
    expect(applyFrame(initialChatState, { type: 'pong' })).toBe(initialChatState)
  })

  it('parses frames safely', () => {
    expect(parseFrame('{"type":"pong"}')).toEqual({ type: 'pong' })
    expect(parseFrame('not json')).toBeNull()
    expect(parseFrame('{"no":"type"}')).toBeNull()
    expect(parseFrame('42')).toBeNull()
  })
})

describe('who said it, and what is unread', () => {
  const thread = [msg(1, 'CUSTOMER'), msg(2, 'KITCHEN', 'ok'), msg(3, 'CUSTOMER', 'thanks'), msg(4, 'MANAGER', 'hello')]

  it('counts only messages from the other side that are newer than the last one seen', () => {
    expect(countUnread(thread, 'customer', 0)).toBe(2) // kitchen + manager
    expect(countUnread(thread, 'staff', 0)).toBe(2) // the two customer messages
    expect(countUnread(thread, 'customer', 4)).toBe(0)
    expect(countUnread(thread, 'staff', 2)).toBe(1)
  })

  it('labels authors from the viewer\'s side', () => {
    expect(authorLabel(thread[0], 'customer')).toBe('You')
    expect(authorLabel(thread[1], 'customer')).toBe('Kitchen')
    expect(authorLabel(thread[3], 'customer')).toBe('Manager')
    expect(authorLabel(thread[0], 'staff')).toBe('Hana')
    expect(authorLabel(thread[1], 'staff')).toBe('You')
  })
})

describe('reconnecting', () => {
  it('waits longer each time, up to 15 seconds', () => {
    expect([0, 1, 2, 3, 10].map(reconnectDelay)).toEqual([1000, 2000, 4000, 8000, 15000])
  })
})
