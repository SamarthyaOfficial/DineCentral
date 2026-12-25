import { describe, expect, it } from 'vitest'
import { safeNext } from './safeNext'

describe('safeNext (open-redirect protection)', () => {
  it('allows normal same-site paths, including query strings', () => {
    expect(safeNext('/checkout')).toBe('/checkout')
    expect(safeNext('/orders/5?x=1')).toBe('/orders/5?x=1')
  })

  it('falls back when missing', () => {
    expect(safeNext(null)).toBe('/store')
    expect(safeNext('')).toBe('/store')
    expect(safeNext(null, '/kitchen')).toBe('/kitchen')
  })

  it.each(['https://evil.example', '//evil.example', '/\\evil.example', 'javascript:alert(1)', 'evil.example'])(
    'rejects %s',
    (bad) => {
      expect(safeNext(bad)).toBe('/store')
    },
  )
})
