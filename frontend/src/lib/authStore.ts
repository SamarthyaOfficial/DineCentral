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

/** Written to a tab that signed out, so it does not silently pick up another tab's login again. */
const SIGNED_OUT = 'signed-out'

/**
 * EACH TAB KEEPS ITS OWN LOGIN (sessionStorage), so a customer and the kitchen can be open side by side in one
 * browser. localStorage only remembers the LAST login, which a newly opened tab starts from.
 */
function readRaw(): string | null {
  let own = sessionStorage.getItem(KEY)
  if (own === null) {
    own = localStorage.getItem(KEY)
    if (own !== null) sessionStorage.setItem(KEY, own)
  }
  return own === SIGNED_OUT ? null : own
}

export function loadSession(): Session | null {
  try {
    const raw = readRaw()
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

export function saveSession(session: Session): void {
  const raw = JSON.stringify(session)
  sessionStorage.setItem(KEY, raw)
  localStorage.setItem(KEY, raw)
  window.dispatchEvent(new Event('dinecentral:auth-changed'))
}

export function clearSession(): void {
  // Forget the remembered login only if it is OURS; another tab may have signed in as someone else.
  if (localStorage.getItem(KEY) === readRaw()) localStorage.removeItem(KEY)
  sessionStorage.setItem(KEY, SIGNED_OUT)
  window.dispatchEvent(new Event('dinecentral:auth-changed'))
}

export const getToken = (): string | null => loadSession()?.token ?? null
