import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../auth/AuthProvider'
import type { KitchenOrder } from '../../lib/types'
import KitchenPage from './KitchenPage'

// No real network or live stream in this test: we fake the API calls and the stream.
vi.mock('../../lib/sse', () => ({ openEventStream: () => () => {}, createSseParser: () => () => {} }))
const api = vi.hoisted(() => ({ fetchKitchenOrders: vi.fn(), moveKitchenOrder: vi.fn(), fetchBranches: vi.fn() }))
vi.mock('../../lib/api', () => api)

const orders: KitchenOrder[] = [
  { id: 11, status: 'PAID', paidAt: new Date().toISOString(), branchId: 1, items: [{ name: 'Margherita', quantity: 2 }] },
  { id: 12, status: 'PREPARING', paidAt: new Date().toISOString(), branchId: 1, items: [{ name: 'Cola', quantity: 1 }] },
  { id: 13, status: 'READY', paidAt: new Date().toISOString(), branchId: 1, items: [{ name: 'Tiramisu', quantity: 3 }] },
]

function renderKitchen() {
  localStorage.setItem('dinecentral.auth', JSON.stringify({ token: 't', user: { id: 1, email: 'k@x.com', fullName: 'Cook', role: 'KITCHEN', branchId: 1 } }))
  return render(
    <AuthProvider>
      <MemoryRouter>
        <KitchenPage />
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('<KitchenPage />', () => {
  beforeEach(() => {
    api.fetchKitchenOrders.mockResolvedValue(orders)
    api.moveKitchenOrder.mockResolvedValue(orders[0])
  })
  afterEach(() => {
    cleanup()
    localStorage.clear()
    vi.clearAllMocks()
  })

  it('sorts orders into New, Preparing and Ready columns with their items', async () => {
    renderKitchen()
    await waitFor(() => expect(screen.getByText('Order #11')).toBeTruthy())
    expect(document.querySelector('#col-paid')?.textContent).toContain('Margherita')
    expect(document.querySelector('#col-preparing')?.textContent).toContain('Cola')
    expect(document.querySelector('#col-ready')?.textContent).toContain('Tiramisu')
  })

  it('a cook taps "Start preparing" and the server is asked to move that order', async () => {
    renderKitchen()
    await waitFor(() => screen.getByRole('button', { name: 'Start preparing' }))
    fireEvent.click(screen.getByRole('button', { name: 'Start preparing' }))
    await waitFor(() => expect(api.moveKitchenOrder).toHaveBeenCalledWith(11, 'PREPARING'))
    // after the tap the board reloads itself to show the new state
    await waitFor(() => expect(api.fetchKitchenOrders.mock.calls.length).toBeGreaterThan(1))
  })

  it('shows the server error when a move is refused', async () => {
    api.moveKitchenOrder.mockRejectedValue(new Error('Cannot change order status from PAID to READY'))
    renderKitchen()
    await waitFor(() => screen.getByRole('button', { name: 'Mark ready' }))
    fireEvent.click(screen.getByRole('button', { name: 'Mark ready' }))
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('Cannot change order status'))
  })

  it('does not offer buttons on the "Ready" column (the counter hands those over)', async () => {
    renderKitchen()
    await waitFor(() => screen.getByText('Order #13'))
    // The only button is the chat toggle: there is no "advance" action in this column.
    const buttons = Array.from(document.querySelectorAll('#col-ready button'))
    expect(buttons.every((b) => b.id.startsWith('chat-toggle-'))).toBe(true)
    expect(document.querySelector('#col-ready [data-track="kitchen-advance"]')).toBeNull()
  })
})
