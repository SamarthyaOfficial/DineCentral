import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import ClockWidget from './ClockWidget'

const api = vi.hoisted(() => ({ fetchMyClock: vi.fn(), clockIn: vi.fn(), clockOut: vi.fn() }))
vi.mock('../lib/api', () => api)

const out = { clockedIn: false, since: null, recent: [] }
const inn = { clockedIn: true, since: new Date(Date.now() - 125 * 60_000).toISOString(), recent: [] }

describe('<ClockWidget />', () => {
  beforeEach(() => {
    api.fetchMyClock.mockResolvedValue(out)
    api.clockIn.mockResolvedValue(inn)
    api.clockOut.mockResolvedValue(out)
  })
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('offers "Clock in" when not clocked in, and clocks in on tap', async () => {
    render(<ClockWidget />)
    await waitFor(() => expect(screen.getByRole('button', { name: 'Clock in' })).toBeTruthy())
    expect(screen.getByText(/Not clocked in/)).toBeTruthy()

    api.fetchMyClock.mockResolvedValue(inn)
    fireEvent.click(screen.getByRole('button', { name: 'Clock in' }))
    await waitFor(() => expect(api.clockIn).toHaveBeenCalled())
    await waitFor(() => expect(screen.getByRole('button', { name: 'Clock out' })).toBeTruthy())
    expect(screen.getByText(/Clocked in · 2h 05m/)).toBeTruthy()
  })

  it('shows the server message if the tap is refused', async () => {
    api.clockIn.mockRejectedValue(new Error('You are already clocked in'))
    render(<ClockWidget />)
    await waitFor(() => screen.getByRole('button', { name: 'Clock in' }))
    fireEvent.click(screen.getByRole('button', { name: 'Clock in' }))
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('already clocked in'))
  })

  it('shows nothing for someone who has no time clock', async () => {
    api.fetchMyClock.mockRejectedValue(new Error('Only employees who belong to a branch have a time clock'))
    const { container } = render(<ClockWidget />)
    await waitFor(() => expect(api.fetchMyClock).toHaveBeenCalled())
    await new Promise((r) => setTimeout(r, 20))
    expect(container.textContent).toBe('')
  })
})
