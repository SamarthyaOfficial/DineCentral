import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import CamerasPage from './CamerasPage'

const api = vi.hoisted(() => ({ fetchBranches: vi.fn() }))
vi.mock('../../lib/api', () => api)

describe('<CamerasPage />', () => {
  beforeEach(() => api.fetchBranches.mockResolvedValue([{ id: 1, name: 'Downtown', address: '', phone: null }]))
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('says clearly that the feeds are simulated and shows six cameras', async () => {
    render(<CamerasPage />)
    expect(document.querySelector('#cctv-simulated')?.textContent).toContain('Simulated')
    expect(document.querySelectorAll('#camera-grid > li')).toHaveLength(6)
    await waitFor(() => expect(api.fetchBranches).toHaveBeenCalled())
  })

  it('enlarges one camera and goes back to the grid', async () => {
    render(<CamerasPage />)
    fireEvent.click(screen.getAllByRole('button', { name: 'Enlarge' })[2])
    expect(document.querySelectorAll('#camera-grid > li')).toHaveLength(1)
    fireEvent.click(screen.getByRole('button', { name: 'Back to grid' }))
    expect(document.querySelectorAll('#camera-grid > li')).toHaveLength(6)
    await waitFor(() => expect(api.fetchBranches).toHaveBeenCalled())
  })

  it('can pause and resume the feeds', async () => {
    render(<CamerasPage />)
    const pause = screen.getByRole('button', { name: 'Pause feeds' })
    fireEvent.click(pause)
    expect(pause.getAttribute('aria-pressed')).toBe('true')
    expect(screen.getByRole('button', { name: 'Resume feeds' })).toBeTruthy()
    await waitFor(() => expect(api.fetchBranches).toHaveBeenCalled())
  })
})
