/**
 * The three door icons: clean line drawings in the same style as the logo (rounded strokes, small nodes),
 * on a soft orange tile. Drawn here as SVG so they stay sharp and look the same on every device (emoji do not).
 */
const ART = {
  // a takeaway bag with a fork on it
  customer: (
    <>
      <path d="M13 18h22l2.2 20.2a2.5 2.5 0 0 1-2.5 2.8H13.3a2.5 2.5 0 0 1-2.5-2.8Z" />
      <path d="M18 22v-7a6 6 0 0 1 12 0v7" />
      <path d="M21 27v3.5a3 3 0 0 0 6 0V27M24 27v10" />
    </>
  ),
  // a chef's hat
  team: (
    <>
      <path d="M15 27c-4.4-.4-7.5-3.6-7.5-7.8 0-4.4 3.6-7.700 8-7.2C17 8.6 20.2 7 24 7s7 1.6 8.5 5c4.4-.5 8 2.8 8 7.2 0 4.200-3.1 7.4-7.5 7.8v11a2 2 0 0 1-2 2H17a2 2 0 0 1-2-2Z" />
      <path d="M15 33.5h18M21 27v-4M27 27v-4" />
    </>
  ),
  // rising bars with a trend line through them
  manager: (
    <>
      <path d="M8 40h32" />
      <path d="M12 40V30h5v10M22 40V25h5v15M32 40V20h5v20" />
      <path d="m11 21 10-8 7 4 10-9" />
      <circle cx="21" cy="13" r="2" />
      <circle cx="28" cy="17" r="2" />
    </>
  ),
} as const

export default function RoleIcon({ role, size = 88 }: { role: keyof typeof ART; size?: number }) {
  return (
    <span aria-hidden="true" style={{ width: size, height: size }}
      className="mx-auto flex items-center justify-center rounded-3xl border border-orange-600/30 bg-orange-600/10">
      <svg viewBox="0 0 48 48" width={size * 0.64} height={size * 0.64} fill="none" stroke="#e2572b" strokeWidth="2.4"
        strokeLinecap="round" strokeLinejoin="round" focusable="false">
        {ART[role]}
      </svg>
    </span>
  )
}
