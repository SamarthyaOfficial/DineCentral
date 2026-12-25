import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import type { Role } from '../lib/types'
import RoleRoute from './RoleRoute'

function loginAs(role: Role) {
  localStorage.setItem(
    'dinecentral.auth',
    JSON.stringify({ token: 't', user: { id: 1, email: 'a@b.c', fullName: 'Ann', role, branchId: null } }),
  )
}

function renderAt(path: string) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/manager/login" element={<p>manager sign-in</p>} />
          <Route path="/team/login" element={<p>team sign-in</p>} />
          <Route path="/store" element={<p>customer storefront</p>} />
          <Route path="/counter" element={<p>counter screen</p>} />
          <Route element={<RoleRoute allowed={['KITCHEN', 'MANAGER']} />}>
            <Route path="/kitchen" element={<p>kitchen screen</p>} />
          </Route>
          <Route element={<RoleRoute allowed={['MANAGER']} />}>
            <Route path="/manager" element={<p>manager dashboard</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('<RoleRoute />', () => {
  beforeEach(() => localStorage.clear())
  afterEach(() => {
    cleanup() // remove what the test rendered so tests can't see each other's leftovers
    localStorage.clear()
  })

  it('sends anonymous visitors to the right sign-in page for that area', () => {
    renderAt('/manager')
    expect(screen.getByText('manager sign-in')).toBeTruthy()
  })

  it('sends anonymous visitors of the kitchen to the team sign-in', () => {
    renderAt('/kitchen')
    expect(screen.getByText('team sign-in')).toBeTruthy()
  })

  it('lets an allowed role in', () => {
    loginAs('KITCHEN')
    renderAt('/kitchen')
    expect(screen.getByText('kitchen screen')).toBeTruthy()
  })

  it('lets a manager into a shared area', () => {
    loginAs('MANAGER')
    renderAt('/kitchen')
    expect(screen.getByText('kitchen screen')).toBeTruthy()
  })

  it('sends a customer who wanders into the manager area back to their own storefront', () => {
    loginAs('CUSTOMER')
    renderAt('/manager')
    expect(screen.getByText('customer storefront')).toBeTruthy()
    expect(screen.queryByText('manager dashboard')).toBeNull()
  })

  it('sends kitchen staff who wander into the manager area to their own screen', () => {
    loginAs('STAFF')
    renderAt('/manager')
    expect(screen.getByText('counter screen')).toBeTruthy()
  })
})
