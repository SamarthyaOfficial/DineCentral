import { useEffect } from 'react'

/**
 * Mounted once at the app root. Does NOTHING unless VITE_CLICKSTREAM_URL is set.
 * When set, it injects the ClickStream tracker script, which will then define
 * window.clickstream (see lib/track.ts). Renders no UI.
 */
export default function Analytics() {
  useEffect(() => {
    const base = import.meta.env.VITE_CLICKSTREAM_URL as string | undefined
    if (!base) return

    const script = document.createElement('script')
    script.src = `${base.replace(/\/$/, '')}/tracker.js`
    script.async = true
    script.dataset.site = 'dinecentral' // becomes the attribute data-site="dinecentral"
    document.head.appendChild(script)

    return () => {
      script.remove()
    }
  }, [])

  return null
}
