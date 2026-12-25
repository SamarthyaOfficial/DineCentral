import { beforeEach, describe, expect, it } from 'vitest'
import { clearSession, loadSession, saveSession, type Session } from './authStore'

const as = (name: string) => ({ token: `token-${name}`, user: { id: 1, email: `${name}@x.com`, fullName: name, role: 'CUSTOMER', branchId: null } }) as Session

/** Another tab signing in only changes localStorage; our tab's own copy must not move. */
const otherTabSignsIn = (name: string) => localStorage.setItem('dinecentral.auth', JSON.stringify(as(name)))

describe('one login per tab', () => {
  beforeEach(() => localStorage.clear())

  it('keeps this tab signed in as itself when another tab signs in as someone else', () => {
    saveSession(as('customer'))
    otherTabSignsIn('cook')
    expect(loadSession()?.token).toBe('token-customer')
  })

  it('a new tab starts from the last login', () => {
    otherTabSignsIn('cook')
    expect(loadSession()?.token).toBe('token-cook')
  })

  it('signing out stays signed out and leaves the other tab\'s login alone', () => {
    saveSession(as('customer'))
    otherTabSignsIn('cook')
    clearSession()
    expect(loadSession()).toBeNull()
    expect(localStorage.getItem('dinecentral.auth')).toContain('token-cook')
  })
})
