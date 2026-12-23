import { afterEach, describe, expect, it, vi } from 'vitest'
import { track } from './track'

describe('track', () => {
  afterEach(() => {
    delete window.clickstream
  })

  it('is a safe no-op when the tracker is absent', () => {
    expect(() => track('view_category', { category: 'pizza' })).not.toThrow()
  })

  it('forwards the event name and props to the tracker when present', () => {
    const spy = vi.fn()
    window.clickstream = { track: spy }
    track('search', { query: 'pizza', results: 6 })
    expect(spy).toHaveBeenCalledWith('search', { query: 'pizza', results: 6 })
  })

  it('swallows errors thrown by the tracker', () => {
    window.clickstream = {
      track: () => {
        throw new Error('boom')
      },
    }
    expect(() => track('remove_from_cart', { item_id: 1 })).not.toThrow()
  })
})
