/** The familiar green-square / red-square food mark. Not colour-only: it has a text label too. */
export default function VegMark({ veg }: { veg: boolean }) {
  const label = veg ? 'Vegetarian' : 'Non-vegetarian'
  return (
    <span
      role="img"
      aria-label={label}
      title={label}
      className={`inline-flex h-4 w-4 shrink-0 items-center justify-center rounded-sm border-2 ${veg ? 'border-green-600' : 'border-red-600'}`}
    >
      <span className={`h-2 w-2 rounded-full ${veg ? 'bg-green-600' : 'bg-red-600'}`} />
    </span>
  )
}
