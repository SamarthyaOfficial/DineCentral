import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import ProtectedRoute from './ProtectedRoute'

function renderAt(path: string) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/login" element={<p>login page</p>} />
          <Route element={<ProtectedRoute />}>
            <Route path="/orders" element={<p>secret orders</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('<ProtectedRoute />', () => {
  beforeEach(() => localStorage.clear())
  afterEach(() => {
    cleanup() // remove what the test rendered so tests can't see each other's leftovers
    localStorage.clear()
  })

  it('redirects anonymous visitors to the login page', () => {
    renderAt('/orders')
    expect(screen.getByText('login page')).toBeTruthy()
    expect(screen.queryByText('secret orders')).toBeNull()
  })

  it('shows the page to a logged-in user', () => {
    localStorage.setItem(
      'dinecentral.auth',
      JSON.stringify({ token: 't', user: { id: 1, email: 'a@b.c', fullName: 'Ann', role: 'CUSTOMER' } }),
    )
    renderAt('/orders')
    expect(screen.getByText('secret orders')).toBeTruthy()
  })
})
