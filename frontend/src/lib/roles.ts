import type { Role } from './types'

// The three "doors" on the first screen. A door only decides which sign-in page to show.
// The real role always comes from the server (the account you log in with).
export type Door = 'customer' | 'team' | 'manager'

/** Which real roles are welcome through each door. */
const DOOR_ROLES: Record<Door, Role[]> = {
  customer: ['CUSTOMER'],
  team: ['KITCHEN', 'STAFF', 'RIDER'],
  manager: ['MANAGER'],
}

const DOOR_LABELS: Record<Door, string> = {
  customer: 'Customer',
  team: 'Restaurant team',
  manager: 'Manager',
}

export const doorRoles = (door: Door): Role[] => DOOR_ROLES[door]
export const doorLabel = (door: Door): string => DOOR_LABELS[door]
export const doorAllows = (door: Door, role: Role): boolean => DOOR_ROLES[door].includes(role)

/** The door a role should normally use. */
export function doorFor(role: Role): Door {
  if (role === 'CUSTOMER') return 'customer'
  if (role === 'MANAGER') return 'manager'
  return 'team'
}

/** Where each role lives once logged in. */
const HOMES: Record<Role, string> = {
  CUSTOMER: '/store',
  KITCHEN: '/kitchen',
  STAFF: '/counter',
  MANAGER: '/manager',
  RIDER: '/rider',
}
export const homeFor = (role: Role): string => HOMES[role]

const ROLE_LABELS: Record<Role, string> = {
  CUSTOMER: 'Customer',
  KITCHEN: 'Kitchen',
  STAFF: 'Counter staff',
  MANAGER: 'Manager',
  RIDER: 'Delivery rider',
}
export const roleLabel = (role: Role): string => ROLE_LABELS[role]

/** Friendly refusal when someone uses the wrong door. */
export function wrongDoorMessage(role: Role): string {
  return `This is a ${roleLabel(role).toLowerCase()} account. Please use the "${doorLabel(doorFor(role))}" entrance instead.`
}

export const loginPathFor = (door: Door): string =>
  door === 'customer' ? '/login' : door === 'team' ? '/team/login' : '/manager/login'
