import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import { ThemeProvider } from '../theme/ThemeProvider'
import GatewayPage from './GatewayPage'

function renderGateway() {
  return render(
    <ThemeProvider>
      <AuthProvider>
        <MemoryRouter>
          <GatewayPage />
        </MemoryRouter>
      </AuthProvider>
    </ThemeProvider>,
  )
}

describe('<GatewayPage />', () => {
  beforeEach(() => localStorage.clear())
  afterEach(() => {
    cleanup() // remove what the test rendered so tests can't see each other's leftovers
    localStorage.clear()
  })

  it('greets visitors with a single "Welcome to DineCentral" heading', () => {
    renderGateway()
    expect(screen.getByRole('heading', { level: 1, name: 'Welcome to DineCentral' })).toBeTruthy()
  })

  it('asks "Who are you?" and offers three real links', () => {
    renderGateway()
    expect(screen.getByRole('heading', { name: 'Who are you?' })).toBeTruthy()
    expect(screen.getByRole('link', { name: /customer/i }).getAttribute('href')).toBe('/store')
    expect(screen.getByRole('link', { name: /restaurant team/i }).getAttribute('href')).toBe('/team/login')
    expect(screen.getByRole('link', { name: /manager/i }).getAttribute('href')).toBe('/manager/login')
  })

  it('offers to continue when someone is already signed in', () => {
    localStorage.setItem(
      'dinecentral.auth',
      JSON.stringify({ token: 't', user: { id: 1, email: 'k@b.c', fullName: 'Kim Cook', role: 'KITCHEN', branchId: 1 } }),
    )
    renderGateway()
    expect(screen.getByText(/Kim Cook/)).toBeTruthy()
    expect(screen.getByRole('link', { name: 'Continue' }).getAttribute('href')).toBe('/kitchen')
  })
})
