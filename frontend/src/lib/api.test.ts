import { describe, expect, it } from 'vitest'
import { describeProblem } from './api'

describe('describeProblem', () => {
  it('prefers per-field validation messages', () => {
    const r = describeProblem(400, { detail: 'Validation failed', fields: { email: 'must be a valid email' } })
    expect(r.message).toBe('email: must be a valid email')
    expect(r.fields.email).toBeDefined()
  })

  it('uses the server detail otherwise', () => {
    expect(describeProblem(401, { detail: 'Invalid email or password' }).message).toBe('Invalid email or password')
  })

  it('falls back to a generic message when the body is not JSON', () => {
    expect(describeProblem(500, null).message).toContain('500')
    expect(describeProblem(404, null).message).toBe('Not found')
  })
})

describe('fetchItems', () => {
  it('sends only the filters that were given', async () => {
    const { vi } = await import('vitest')
    const { fetchItems } = await import('./api')
    const spy = vi.fn().mockResolvedValue({ ok: true, json: async () => [] })
    vi.stubGlobal('fetch', spy)
    await fetchItems({ category: 'pizza', diet: 'veg' })
    await fetchItems({})
    expect(spy.mock.calls[0][0]).toBe('/api/menu-items?category=pizza&diet=veg')
    expect(spy.mock.calls[1][0]).toBe('/api/menu-items')
    vi.unstubAllGlobals()
  })
})

describe('fetchMoodSearch', () => {
  it('encodes the query and only adds diet when given', async () => {
    const { vi } = await import('vitest')
    const { fetchMoodSearch } = await import('./api')
    const spy = vi.fn().mockResolvedValue({ ok: true, json: async () => [] })
    vi.stubGlobal('fetch', spy)
    await fetchMoodSearch('sugar rush & cream', 'veg')
    await fetchMoodSearch('spicy')
    expect(spy.mock.calls[0][0]).toBe('/api/search/mood?q=sugar+rush+%26+cream&diet=veg')
    expect(spy.mock.calls[1][0]).toBe('/api/search/mood?q=spicy')
    vi.unstubAllGlobals()
  })
})
