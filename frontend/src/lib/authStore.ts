// The logged-in session lives in localStorage so a refresh keeps you logged in.
// TRADE-OFF (see docs/decisions/0007): localStorage is readable by any script on the page, so an
// XSS bug could steal the token. An httpOnly cookie avoids that but needs CSRF protection.
// We keep tokens short-lived (60 min) and never render untrusted HTML to limit the risk.
import type { User } from './types'

const KEY = 'dinecentral.auth'

export interface Session {
  token: string
  user: User
}

export function loadSession(): Session | null {
  try {
    const raw = localStorage.getItem(KEY)
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

export function saveSession(session: Session): void {
  localStorage.setItem(KEY, JSON.stringify(session))
  window.dispatchEvent(new Event('dinecentral:auth-changed'))
}

export function clearSession(): void {
  localStorage.removeItem(KEY)
  window.dispatchEvent(new Event('dinecentral:auth-changed'))
}

export const getToken = (): string | null => loadSession()?.token ?? null
