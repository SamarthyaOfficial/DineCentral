import { useTheme } from '../theme/ThemeProvider'

/** Sun/moon switch. `aria-pressed` tells screen readers whether dark mode is currently on. */
export default function ThemeToggle() {
  const { theme, toggle } = useTheme()
  const dark = theme === 'dark'
  return (
    <button
      type="button"
      id="theme-toggle"
      data-track="theme-toggle"
      aria-pressed={dark}
      aria-label={dark ? 'Switch to light mode' : 'Switch to dark mode'}
      title={dark ? 'Switch to light mode' : 'Switch to dark mode'}
      onClick={toggle}
      className="rounded-lg border border-gray-300 px-2 py-1 text-sm hover:bg-gray-50"
    >
      <span aria-hidden="true">{dark ? '☀️' : '🌙'}</span>
    </button>
  )
}
