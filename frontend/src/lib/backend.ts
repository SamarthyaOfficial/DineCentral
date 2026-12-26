/**
 * Where the backend lives. Empty in development and on the backend's own address (same website, so plain
 * "/api/..." works). On Vercel the build sets VITE_BACKEND_URL to the backend's address.
 */
const BACKEND = (import.meta.env.VITE_BACKEND_URL ?? '').replace(/\/+$/, '')

export const apiUrl = (path: string): string => BACKEND + path

/** The same address for WebSockets: http becomes ws, https becomes wss. */
export function wsUrl(path: string): string {
  const base = BACKEND || window.location.origin
  return base.replace(/^http/, 'ws') + path
}
