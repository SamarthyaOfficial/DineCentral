import { render } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import Analytics from './Analytics'

describe('<Analytics />', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
    document.head.querySelectorAll('script[data-site]').forEach((s) => s.remove())
  })

  it('injects nothing when VITE_CLICKSTREAM_URL is empty', () => {
    vi.stubEnv('VITE_CLICKSTREAM_URL', '')
    render(<Analytics />)
    expect(document.head.querySelector('script[data-site]')).toBeNull()
  })

  it('injects the tracker script when the URL is set', () => {
    vi.stubEnv('VITE_CLICKSTREAM_URL', 'http://localhost:9000/')
    render(<Analytics />)
    const script = document.head.querySelector<HTMLScriptElement>('script[data-site]')
    expect(script?.src).toBe('http://localhost:9000/tracker.js')
    expect(script?.dataset.site).toBe('dinecentral')
    expect(script?.async).toBe(true)
  })
})
