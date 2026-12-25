import { useDiet } from '../diet/DietProvider'
import type { Diet } from '../lib/diet'

const OPTIONS: { value: Diet; label: string }[] = [
  { value: 'all', label: 'All' },
  { value: 'veg', label: 'Veg' },
  { value: 'nonveg', label: 'Non-veg' },
]

/**
 * A group of real radio buttons (keyboard and screen-reader friendly), styled as pills.
 * Only one can be chosen; the choice is remembered by DietProvider.
 */
export default function DietToggle() {
  const { diet, setDiet } = useDiet()
  return (
    <fieldset id="diet-filter" data-track="diet-filter" className="flex items-center gap-2">
      <legend className="sr-only">Dietary preference</legend>
      {OPTIONS.map((o) => {
        const active = diet === o.value
        return (
          <label
            key={o.value}
            htmlFor={`diet-${o.value}`}
            className={`cursor-pointer rounded-full border px-3 py-1 text-sm has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-orange-500 ${
              active ? 'border-orange-600 bg-orange-600 text-white' : 'border-gray-300 hover:bg-gray-50'
            }`}
          >
            <input
              type="radio"
              id={`diet-${o.value}`}
              name="diet"
              value={o.value}
              checked={active}
              onChange={() => setDiet(o.value)}
              // A radio does not fire onChange when clicked while already selected, so clicking the
              // active Veg / Non-veg choice again clears it (back to All).
              onClick={() => {
                if (active && o.value !== 'all') setDiet('all')
              }}
              className="sr-only"
            />
            {o.value === 'veg' && <span aria-hidden="true">🟢 </span>}
            {o.value === 'nonveg' && <span aria-hidden="true">🔴 </span>}
            {o.label}
            {active && o.value !== 'all' && <span aria-hidden="true"> ✕</span>}
            {active && o.value !== 'all' && <span className="sr-only"> (selected, click to clear)</span>}
          </label>
        )
      })}
    </fieldset>
  )
}
