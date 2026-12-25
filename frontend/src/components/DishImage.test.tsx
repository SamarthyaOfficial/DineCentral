import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import type { MenuItem } from '../lib/types'
import DishImage from './DishImage'

const base: MenuItem = {
  id: 1, name: 'Margherita', description: 'x', price: 10, vegetarian: true,
  categorySlug: 'pizza', categoryName: 'Pizza', emoji: '🍕', imageUrl: null, details: null, tasteTags: [],
}

describe('<DishImage />', () => {
  afterEach(cleanup)

  it('draws placeholder art with the dish emoji when there is no photo', () => {
    render(<DishImage item={base} size="thumb" />)
    const art = screen.getByRole('img', { name: 'Margherita (illustration)' })
    expect(art.textContent).toContain('🍕')
  })

  it('shows the real photo when one exists', () => {
    render(<DishImage item={{ ...base, imageUrl: '/dishes/margherita.webp' }} size="hero" />)
    const img = screen.getByAltText('Margherita') as HTMLImageElement
    expect(img.getAttribute('src')).toBe('/dishes/margherita.webp')
  })

  it('falls back to the placeholder if the photo fails to load', () => {
    render(<DishImage item={{ ...base, imageUrl: '/dishes/missing.webp' }} size="thumb" />)
    fireEvent.error(screen.getByAltText('Margherita'))
    expect(screen.getByRole('img', { name: 'Margherita (illustration)' })).toBeTruthy()
  })
})
