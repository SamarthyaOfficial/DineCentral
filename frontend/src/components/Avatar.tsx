/** The person's initial in a circle. Decorative: whoever uses it supplies the accessible name. */
export default function Avatar({ name, size = 36 }: { name: string; size?: number }) {
  return (
    <span aria-hidden="true" style={{ width: size, height: size, fontSize: size * 0.45 }}
      className="inline-flex shrink-0 select-none items-center justify-center rounded-full bg-orange-600 font-semibold text-white">
      {name.trim().charAt(0).toUpperCase() || '?'}
    </span>
  )
}
