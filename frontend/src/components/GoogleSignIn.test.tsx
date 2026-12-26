import { act, cleanup, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import GoogleSignIn from './GoogleSignIn'

const api = vi.hoisted(() => ({ fetchConfig: vi.fn(), loginWithGoogle: vi.fn() }))
vi.mock('../lib/api', () => api)

const show = () => render(<AuthProvider><GoogleSignIn onSignedIn={() => {}} /></AuthProvider>)

describe('<GoogleSignIn />', () => {
  const renderButton = vi.fn()
  beforeEach(() => {
    vi.useFakeTimers()
    window.google = { accounts: { id: { initialize: vi.fn(), renderButton } } }
  })
  afterEach(() => {
    cleanup()
    vi.useRealTimers()
    vi.clearAllMocks()
    delete window.google
  })

  it('keeps asking while the server wakes, then draws the button', async () => {
    api.fetchConfig.mockRejectedValueOnce(new Error('asleep')).mockResolvedValue({ googleClientId: 'abc', deliveryFee: 3.5 })
    show()
    await act(() => vi.advanceTimersByTimeAsync(0))
    expect(screen.getByRole('status').textContent).toContain('waking up')
    await act(() => vi.advanceTimersByTimeAsync(3100))
    expect(api.fetchConfig).toHaveBeenCalledTimes(2)
    expect(renderButton).toHaveBeenCalled()
  })

  it('shows nothing when Google sign-in is not configured', async () => {
    api.fetchConfig.mockResolvedValue({ googleClientId: null, deliveryFee: 3.5 })
    const { container } = show()
    await act(() => vi.advanceTimersByTimeAsync(0))
    expect(container.textContent).toBe('')
  })
})
