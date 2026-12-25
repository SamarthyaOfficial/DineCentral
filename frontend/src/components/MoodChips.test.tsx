import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, describe, expect, it } from 'vitest'
import MoodChips from './MoodChips'

describe('<MoodChips />', () => {
  afterEach(cleanup)

  it('offers one-tap mood searches as real, correctly encoded links', () => {
    render(<MemoryRouter><MoodChips /></MemoryRouter>)
    expect(screen.getByRole('link', { name: /Spicy/ }).getAttribute('href')).toBe('/search?q=spicy')
    expect(screen.getByRole('link', { name: /Sugar rush/ }).getAttribute('href')).toBe('/search?q=sugar%20rush')
    expect(screen.getAllByRole('link').length).toBeGreaterThanOrEqual(5)
  })
})
