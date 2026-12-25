import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { DashboardData } from '../../lib/types'
import DashboardPage from './DashboardPage'

const api = vi.hoisted(() => ({ fetchDashboard: vi.fn(), fetchBranches: vi.fn() }))
vi.mock('../../lib/api', () => api)

const data: DashboardData = {
  branchId: null, days: 3,
  kpis: { ordersToday: 4, revenueToday: 52.5, ordersInRange: 9, revenueInRange: 180, averageOrderValue: 20, activeOrders: 2, staffClockedIn: 3 },
  daily: [
    { date: '2026-03-01', orders: 2, revenue: 40 },
    { date: '2026-03-02', orders: 3, revenue: 87.5 },
    { date: '2026-03-03', orders: 4, revenue: 52.5 },
  ],
  topDishes: [{ name: 'Tiramisu', quantity: 12, revenue: 78 }, { name: 'Cola', quantity: 6, revenue: 15 }],
  branches: [{ branchId: 1, name: 'Downtown', orders: 6, revenue: 120 }, { branchId: 2, name: 'Riverside', orders: 3, revenue: 60 }],
}

describe('<DashboardPage />', () => {
  beforeEach(() => {
    api.fetchDashboard.mockResolvedValue(data)
    api.fetchBranches.mockResolvedValue([{ id: 1, name: 'Downtown', address: '', phone: null }, { id: 2, name: 'Riverside', address: '', phone: null }])
  })
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('shows the key numbers, top dishes and every branch', async () => {
    render(<DashboardPage />)
    await waitFor(() => expect(document.querySelector('#kpi-orders-today')).toBeTruthy())
    expect(document.querySelector('#kpi-orders-today')?.textContent).toContain('4')
    expect(document.querySelector('#kpi-revenue-today')?.textContent).toContain('$52.50')
    expect(document.querySelector('#kpi-staff')?.textContent).toContain('3')
    expect(document.querySelector('#top-dishes')?.textContent).toContain('Tiramisu')
    expect(document.querySelector('#top-dishes')?.textContent).toContain('12 sold')
    expect(document.querySelector('#branch-table')?.textContent).toContain('Riverside')
  })

  it('draws one bar per day and offers the same data as a table', async () => {
    render(<DashboardPage />)
    await waitFor(() => expect(document.querySelector('#daily-chart')).toBeTruthy())
    expect(document.querySelector('#daily-chart')?.getAttribute('aria-label')).toContain('table below')
    expect(document.querySelectorAll('#daily-chart > div')).toHaveLength(3)
    expect(screen.getByText('Show as a table')).toBeTruthy()
  })

  it('asks the server again when the branch or period changes', async () => {
    render(<DashboardPage />)
    await waitFor(() => expect(api.fetchDashboard).toHaveBeenCalledWith(7, undefined))
    await waitFor(() => screen.getByRole('option', { name: 'Riverside' }))
    fireEvent.change(screen.getByLabelText('Branch'), { target: { value: '2' } })
    await waitFor(() => expect(api.fetchDashboard).toHaveBeenCalledWith(7, 2))
    fireEvent.change(screen.getByLabelText('Period'), { target: { value: '30' } })
    await waitFor(() => expect(api.fetchDashboard).toHaveBeenCalledWith(30, 2))
  })

  it('shows the server error when the dashboard cannot load', async () => {
    api.fetchDashboard.mockRejectedValue(new Error('days must be between 1 and 90'))
    render(<DashboardPage />)
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('days must be'))
  })
})
