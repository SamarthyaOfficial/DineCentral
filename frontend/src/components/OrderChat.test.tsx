import { act, cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import OrderChat from './OrderChat'

/** A stand-in for the browser's WebSocket that lets the test play the server's part. */
class FakeSocket {
  static instances: FakeSocket[] = []
  static OPEN = 1
  readyState = 0
  sent: string[] = []
  onopen: (() => void) | null = null
  onmessage: ((e: { data: string }) => void) | null = null
  onclose: (() => void) | null = null
  url: string
  constructor(url: string) {
    this.url = url
    FakeSocket.instances.push(this)
  }
  send(data: string) {
    this.sent.push(data)
  }
  close() {
    this.readyState = 3
    this.onclose?.()
  }
  // test helpers
  open() {
    this.readyState = 1
    this.onopen?.()
  }
  serverSays(frame: object) {
    this.onmessage?.({ data: JSON.stringify(frame) })
  }
}

const message = (id: number, senderRole: string, body: string) => ({
  id, orderId: 7, senderId: senderRole === 'CUSTOMER' ? 1 : 2, senderRole, senderName: 'Hana', body, createdAt: '2026-12-25T10:00:00Z',
})

describe('OrderChat', () => {
  beforeEach(() => {
    FakeSocket.instances = []
    vi.stubGlobal('WebSocket', FakeSocket)
    localStorage.setItem('dinecentral.auth', JSON.stringify({ token: 'tok-123', user: { id: 1, role: 'CUSTOMER' } }))
  })
  afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
    localStorage.clear()
  })

  const socket = () => FakeSocket.instances[FakeSocket.instances.length - 1]

  it('stays disconnected while closed (staff view) and connects when opened', () => {
    render(<OrderChat orderId={7} viewer="staff" />)
    expect(FakeSocket.instances).toHaveLength(0)
    fireEvent.click(screen.getByRole('button', { name: /Chat with customer/ }))
    expect(FakeSocket.instances).toHaveLength(1)
    expect(socket().url).toMatch(/\/ws\/chat$/)
  })

  it('joins with the order id, shows history, sends and receives', () => {
    render(<OrderChat orderId={7} viewer="customer" defaultOpen />)
    act(() => socket().open())
    expect(JSON.parse(socket().sent[0])).toMatchObject({ type: 'join', orderId: 7 })

    act(() => socket().serverSays({ type: 'joined', orderId: 7, canSend: true, messages: [message(1, 'KITCHEN', 'Got it')] }))
    expect(screen.getByText('Got it')).toBeTruthy()

    fireEvent.change(screen.getByLabelText('Your message'), { target: { value: '  Please make it less spicy  ' } })
    fireEvent.click(screen.getByRole('button', { name: 'Send' }))
    expect(JSON.parse(socket().sent[1])).toEqual({ type: 'message', body: 'Please make it less spicy' })
    expect((screen.getByLabelText('Your message') as HTMLInputElement).value).toBe('') // cleared after sending

    act(() => socket().serverSays({ type: 'message', message: message(2, 'CUSTOMER', 'Please make it less spicy') }))
    expect(screen.getByText('Please make it less spicy', { selector: 'p' })).toBeTruthy()
  })

  it('shows an unread badge while collapsed and clears it on opening', () => {
    render(<OrderChat orderId={7} viewer="customer" connectWhenClosed />)
    act(() => socket().open())
    act(() => socket().serverSays({ type: 'joined', orderId: 7, canSend: true, messages: [] }))
    act(() => socket().serverSays({ type: 'message', message: message(5, 'KITCHEN', 'Extra sugar?') }))
    expect(screen.getByText(/1 new/)).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: /Message the kitchen/ }))
    expect(screen.queryByText(/1 new/)).toBeNull()
  })

  it('puts my messages and theirs on different sides and shows who is online', () => {
    render(<OrderChat orderId={7} viewer="customer" defaultOpen />)
    act(() => socket().open())
    act(() => socket().serverSays({ type: 'joined', orderId: 7, canSend: true, messages: [message(1, 'CUSTOMER', 'mine'), message(2, 'KITCHEN', 'theirs')] }))
    expect(screen.getByText('mine').closest('li')?.className).toContain('justify-end')
    expect(screen.getByText('theirs').closest('li')?.className).toContain('justify-start')
    act(() => socket().serverSays({ type: 'presence', customerOnline: true, restaurantOnline: true }))
    expect(screen.getByText(/Kitchen online/)).toBeTruthy()
    act(() => socket().serverSays({ type: 'presence', customerOnline: true, restaurantOnline: false }))
    expect(screen.getByText(/Kitchen offline/)).toBeTruthy()
  })

  it('becomes read-only when the order is handed over', () => {
    render(<OrderChat orderId={7} viewer="customer" defaultOpen />)
    act(() => socket().open())
    act(() => socket().serverSays({ type: 'joined', orderId: 7, canSend: true, messages: [] }))
    expect((screen.getByLabelText('Your message') as HTMLInputElement).disabled).toBe(false)
    act(() => socket().serverSays({ type: 'status', canSend: false }))
    expect((screen.getByLabelText('Your message') as HTMLInputElement).disabled).toBe(true)
    expect(screen.getByText(/chat is closed/)).toBeTruthy()
  })

  it('does not reconnect after the server refuses the join', () => {
    vi.useFakeTimers()
    render(<OrderChat orderId={7} viewer="customer" defaultOpen />)
    act(() => socket().open())
    act(() => socket().serverSays({ type: 'error', message: 'That chat is not available' }))
    expect(screen.getByRole('alert').textContent).toContain('not available')
    act(() => socket().close())
    act(() => { vi.advanceTimersByTime(60_000) })
    expect(FakeSocket.instances).toHaveLength(1)
    vi.useRealTimers()
  })

  it('reconnects after an unexpected drop', () => {
    vi.useFakeTimers()
    render(<OrderChat orderId={7} viewer="customer" defaultOpen />)
    act(() => socket().open())
    act(() => socket().serverSays({ type: 'joined', orderId: 7, canSend: true, messages: [] }))
    act(() => socket().close())
    act(() => { vi.advanceTimersByTime(1100) })
    expect(FakeSocket.instances).toHaveLength(2)
    vi.useRealTimers()
  })
})
