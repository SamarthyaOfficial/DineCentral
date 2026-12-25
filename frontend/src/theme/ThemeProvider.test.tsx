import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import ThemeToggle from '../components/ThemeToggle'
import { ThemeProvider } from './ThemeProvider'

function renderToggle() {
  return render(
    <ThemeProvider>
      <ThemeToggle />
    </ThemeProvider>,
  )
}

describe('theme switch', () => {
  beforeEach(() => {
    localStorage.clear()
    document.documentElement.classList.remove('dark')
  })
  afterEach(() => {
    cleanup()
    localStorage.clear()
    document.documentElement.classList.remove('dark')
  })

  it('starts light when nothing is saved (jsdom reports no dark preference)', () => {
    renderToggle()
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(screen.getByRole('button').getAttribute('aria-pressed')).toBe('false')
  })

  it('toggles dark mode on the page and remembers it', () => {
    renderToggle()
    fireEvent.click(screen.getByRole('button'))
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(localStorage.getItem('dinecentral.theme')).toBe('dark')
    expect(screen.getByRole('button').getAttribute('aria-pressed')).toBe('true')

    fireEvent.click(screen.getByRole('button'))
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(localStorage.getItem('dinecentral.theme')).toBe('light')
  })

  it('restores a saved dark choice on the next visit', () => {
    localStorage.setItem('dinecentral.theme', 'dark')
    renderToggle()
    expect(document.documentElement.classList.contains('dark')).toBe(true)
  })
})
