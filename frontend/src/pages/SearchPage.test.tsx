import { cleanup, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import { CartProvider } from '../cart/CartProvider'
import { DietProvider } from '../diet/DietProvider'
import type { MenuItem } from '../lib/types'
import SearchPage from './SearchPage'

const dish: MenuItem = {
  id: 7, name: 'Penne Arrabbiata', description: 'Spicy tomato pasta', price: 10.5, vegetarian: true,
  categorySlug: 'pasta', categoryName: 'Pasta', emoji: '🌶️', imageUrl: null, details: null, tasteTags: ['spicy', 'tangy'],
}

function renderAt(url: string) {
  return render(
    <AuthProvider>
      <CartProvider>
        <DietProvider>
          <MemoryRouter initialEntries={[url]}>
            <SearchPage />
          </MemoryRouter>
        </DietProvider>
      </CartProvider>
    </AuthProvider>,
  )
}

describe('<SearchPage />', () => {
  beforeEach(() => localStorage.clear())
  afterEach(() => {
    cleanup()
    vi.unstubAllGlobals()
    localStorage.clear()
  })

  it('smart mode calls the mood endpoint and shows WHY each dish matched', async () => {
    const fetchSpy = vi.fn().mockResolvedValue({
      ok: true,
      json: async () => [{ item: dish, score: 0.7, matchedTags: ['spicy', 'tangy'] }],
    })
    vi.stubGlobal('fetch', fetchSpy)
    renderAt('/search?q=chatpata')

    await waitFor(() => expect(screen.getByText('Penne Arrabbiata')).toBeTruthy())
    expect(fetchSpy.mock.calls[0][0]).toBe('/api/search/mood?q=chatpata')
    expect(screen.getByText(/Matched: spicy · tangy/)).toBeTruthy()
  })

  it('exact mode uses the plain keyword endpoint and shows no match reasons', async () => {
    const fetchSpy = vi.fn().mockResolvedValue({ ok: true, json: async () => [dish] })
    vi.stubGlobal('fetch', fetchSpy)
    renderAt('/search?q=penne&mode=exact')

    await waitFor(() => expect(screen.getByText('Penne Arrabbiata')).toBeTruthy())
    expect(fetchSpy.mock.calls[0][0]).toBe('/api/menu-items?q=penne')
    expect(screen.queryByText(/Matched:/)).toBeNull()
  })

  it('offers exact-word search when smart search fails', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 503, json: async () => ({ detail: 'Smart search is unavailable right now.' }) }))
    renderAt('/search?q=spicy')

    await waitFor(() => expect(screen.getByRole('alert')).toBeTruthy())
    expect(screen.getByRole('link', { name: /exact-word search/i }).getAttribute('href')).toBe('/search?q=spicy&mode=exact')
  })

  it('passes the veg filter to smart search', async () => {
    localStorage.setItem('dinecentral.diet', 'veg')
    const fetchSpy = vi.fn().mockResolvedValue({ ok: true, json: async () => [] })
    vi.stubGlobal('fetch', fetchSpy)
    renderAt('/search?q=spicy')

    await waitFor(() => expect(fetchSpy).toHaveBeenCalled())
    expect(fetchSpy.mock.calls[0][0]).toBe('/api/search/mood?q=spicy&diet=veg')
  })
})
