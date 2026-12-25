import { describe, expect, it } from 'vitest'
import { doorAllows, doorFor, homeFor, loginPathFor, wrongDoorMessage } from './roles'
import type { Role } from './types'

describe('roles and doors', () => {
  it('sends each role to its own interface', () => {
    expect(homeFor('CUSTOMER')).toBe('/store')
    expect(homeFor('KITCHEN')).toBe('/kitchen')
    expect(homeFor('STAFF')).toBe('/counter')
    expect(homeFor('MANAGER')).toBe('/manager')
  })

  it('lets each door admit only its own roles', () => {
    expect(doorAllows('customer', 'CUSTOMER')).toBe(true)
    expect(doorAllows('customer', 'MANAGER')).toBe(false)
    expect(doorAllows('team', 'KITCHEN')).toBe(true)
    expect(doorAllows('team', 'STAFF')).toBe(true)
    expect(doorAllows('team', 'CUSTOMER')).toBe(false)
    expect(doorAllows('manager', 'STAFF')).toBe(false)
  })

  it('every role has a door that admits it (no role is locked out of the front screen)', () => {
    const all: Role[] = ['CUSTOMER', 'KITCHEN', 'STAFF', 'MANAGER']
    for (const r of all) expect(doorAllows(doorFor(r), r)).toBe(true)
  })

  it('explains a wrong-door attempt politely', () => {
    expect(wrongDoorMessage('MANAGER')).toContain('Manager')
    expect(wrongDoorMessage('CUSTOMER')).toContain('Customer')
  })

  it('has a sign-in page for each door', () => {
    expect(loginPathFor('customer')).toBe('/login')
    expect(loginPathFor('team')).toBe('/team/login')
    expect(loginPathFor('manager')).toBe('/manager/login')
  })
})
