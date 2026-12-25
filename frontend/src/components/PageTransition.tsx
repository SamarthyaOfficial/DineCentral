import { useLocation, useOutlet } from 'react-router-dom'

/**
 * Renders the current page, with a quick slide-and-fade-in when the address changes (the .page-enter
 * style in index.css, which is switched off for people who ask for reduced motion).
 *
 * The new page is shown AT ONCE. An earlier version waited for the old page's exit animation first;
 * browsers pause animations while another window (such as Google's sign-in pop-up) is in front, which
 * could leave the old page stuck on screen after signing in.
 */
export default function PageTransition() {
  const location = useLocation()
  const outlet = useOutlet() // the page React Router would render at this position
  // Keyed by pathname, so changing only ?query parts (like a search) does not re-animate.
  return (
    <div key={location.pathname} className="page-enter">
      {outlet}
    </div>
  )
}
