import { AnimatePresence, motion, useReducedMotion } from 'motion/react'
import { useLocation, useOutlet } from 'react-router-dom'

/**
 * Renders the current page with a quick slide-and-fade when the address changes: the old page
 * slides out to the left, the new one slides in from the right.
 *  - mode="wait": finish the exit before the next page enters (never two pages at once).
 *  - Keyed by pathname, so changing only ?query parts (like a search) does not re-animate.
 *  - Skipped entirely when the user has "reduce motion" switched on.
 */
export default function PageTransition() {
  const location = useLocation()
  const outlet = useOutlet() // the page React Router would render at this position
  const reduce = useReducedMotion()

  if (reduce) return <>{outlet}</>

  return (
    <AnimatePresence mode="wait" initial={false}>
      <motion.div
        key={location.pathname}
        initial={{ opacity: 0, x: 40 }}
        animate={{ opacity: 1, x: 0 }}
        exit={{ opacity: 0, x: -40 }}
        transition={{ duration: 0.18, ease: 'easeOut' }}
      >
        {outlet}
      </motion.div>
    </AnimatePresence>
  )
}
