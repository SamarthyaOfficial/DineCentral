import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import CreditsPage from './CreditsPage'

describe('<CreditsPage />', () => {
  afterEach(cleanup)

  it('explains where the photos come from and links to the source site', () => {
    render(<CreditsPage />)
    expect(screen.getByRole('heading', { name: 'Photo credits' })).toBeTruthy()
    expect(screen.getByRole('link', { name: 'Wikimedia Commons' }).getAttribute('href')).toBe('https://commons.wikimedia.org')
  })
})
