import { useId } from 'react'

/**
 * The DineCentral mark: a rounded badge holding a "D" that doubles as a plate (the dot is the
 * centre of the plate: "Central"). Drawn as SVG so it stays sharp at any size and needs no file.
 */
export function LogoMark({ size = 36 }: { size?: number }) {
  const gradientId = `lm-${useId().replace(/:/g, '')}` // unique per instance; colons are not valid in url(#...)
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true" focusable="false" className="shrink-0">
      <defs>
        <linearGradient id={gradientId} x1="6" y1="4" x2="42" y2="46" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fdba74" />
          <stop offset="0.45" stopColor="#f97316" />
          <stop offset="1" stopColor="#c2410c" />
        </linearGradient>
      </defs>
      <rect width="48" height="48" rx="13" fill={`url(#${gradientId})`} />
      <rect x="1" y="1" width="46" height="46" rx="12" fill="none" stroke="#fff" strokeOpacity="0.25" />
      {/* the "D": a straight stem plus a rounded bowl */}
      <path d="M16 12.5V35.5M16 12.5H23.5C30.5 12.5 35 17.2 35 24s-4.5 11.5-11.5 11.5H16" fill="none" stroke="#fff" strokeWidth="4.2" strokeLinecap="round" strokeLinejoin="round" />
      {/* the plate centre */}
      <circle cx="25.5" cy="24" r="3.2" fill="#fff" />
    </svg>
  )
}

/**
 * Mark + wordmark. "Dine" is set in an italic serif, "CENTRAL" in spaced capitals: warm and
 * editorial, like a restaurant menu. The text is real text (not an image), so it stays readable
 * for screen readers and adapts to light/dark mode.
 */
export default function Logo({ size = 'md' }: { size?: 'md' | 'lg' }) {
  const lg = size === 'lg'
  return (
    <span className="inline-flex items-center gap-2.5">
      <LogoMark size={lg ? 52 : 36} />
      <span className={`flex items-baseline gap-1.5 leading-none ${lg ? 'text-4xl' : 'text-2xl'}`}>
        <span className="text-brand-gradient font-display font-bold italic tracking-tight">Dine</span>
        <span className={`font-sans font-semibold uppercase tracking-[0.2em] ${lg ? 'text-lg' : 'text-xs'}`}>Central</span>
      </span>
    </span>
  )
}
