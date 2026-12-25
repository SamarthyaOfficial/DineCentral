import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import AccountPage from './AccountPage'

const api = vi.hoisted(() => ({ fetchOrders: vi.fn(), renameMe: vi.fn(), changePassword: vi.fn() }))
vi.mock('../lib/api', () => api)

const user = { id: 1, email: 'n@x.com', fullName: 'Nina', role: 'CUSTOMER', branchId: null }

function renderPage() {
  localStorage.setItem('dinecentral.auth', JSON.stringify({ token: 't', user }))
  return render(<AuthProvider><MemoryRouter><AccountPage /></MemoryRouter></AuthProvider>)
}

describe('<AccountPage />', () => {
  beforeEach(() => {
    localStorage.clear()
    api.fetchOrders.mockResolvedValue([
      { id: 9, status: 'COMPLETED', total: 13, branchId: 1, branchName: 'Downtown', createdAt: '2026-12-01T10:00:00Z', paidAt: null,
        items: [{ menuItemId: 1, name: 'Tiramisu', unitPrice: 6.5, quantity: 2, lineTotal: 13 }] },
    ])
  })
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('shows the person and their order history', async () => {
    renderPage()
    expect(screen.getByRole('heading', { level: 1, name: 'Nina' })).toBeTruthy()
    await screen.findByText('Order #9')
    expect(screen.getByText(/2× Tiramisu/)).toBeTruthy()
  })

  it('saves a new name and shows it at once', async () => {
    api.renameMe.mockResolvedValue({ ...user, fullName: 'Nina Shah' })
    renderPage()
    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'Nina Shah' } })
    fireEvent.click(screen.getByRole('button', { name: 'Save name' }))
    await screen.findByRole('heading', { level: 1, name: 'Nina Shah' })
    expect(api.renameMe).toHaveBeenCalledWith('Nina Shah')
  })

  it('reports a wrong current password', async () => {
    api.changePassword.mockRejectedValue(new Error('Your current password is not correct'))
    renderPage()
    fireEvent.change(screen.getByLabelText('Current password'), { target: { value: 'nope' } })
    fireEvent.change(screen.getByLabelText(/New password/), { target: { value: 'long-enough-1' } })
    fireEvent.click(screen.getByRole('button', { name: 'Change password' }))
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('not correct'))
  })
})
