import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../../auth/AuthProvider'
import RiderPage from './RiderPage'

vi.mock('../../lib/sse', () => ({ openEventStream: () => () => {}, createSseParser: () => () => {} }))
const api = vi.hoisted(() => ({ fetchRiderBoard: vi.fn(), riderAction: vi.fn() }))
vi.mock('../../lib/api', () => api)

const delivery = (id: number, mine: boolean, status: string) => ({
  id, status, address: `${id} Lake Road`, phone: mine ? '+91 98765 43210' : null, total: 16.5, branchName: 'Downtown', mine,
  items: [{ name: 'Tiramisu', quantity: 2 }],
})

describe('<RiderPage />', () => {
  beforeEach(() => {
    api.fetchRiderBoard.mockResolvedValue({ open: [delivery(1, false, 'PREPARING')], mine: [delivery(2, true, 'READY')] })
    api.riderAction.mockResolvedValue(undefined)
  })
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('accepts an open delivery and picks up a finished one', async () => {
    render(<AuthProvider><MemoryRouter><RiderPage /></MemoryRouter></AuthProvider>)
    await screen.findByText('Order #1')
    fireEvent.click(screen.getByRole('button', { name: 'Accept delivery' }))
    await waitFor(() => expect(api.riderAction).toHaveBeenCalledWith(1, 'accept'))
    fireEvent.click(screen.getByRole('button', { name: 'I have picked it up' }))
    await waitFor(() => expect(api.riderAction).toHaveBeenCalledWith(2, 'picked-up'))
  })
})
