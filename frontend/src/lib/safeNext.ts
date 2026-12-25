/**
 * Where to go after login. The `next` value comes from the URL, which an attacker can craft:
 *   /login?next=https://evil.example   (OPEN REDIRECT: users land on a phishing page after logging in)
 * So we only accept same-site paths: must start with a single "/" (not "//", which browsers treat
 * as "another host"), and must not contain backslashes or a scheme.
 */
export function safeNext(next: string | null, fallback = '/store'): string {
  if (!next) return fallback
  if (!next.startsWith('/') || next.startsWith('//') || next.includes('\\')) return fallback
  return next
}
