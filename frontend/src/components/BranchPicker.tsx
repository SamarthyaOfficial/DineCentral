import { fetchBranches } from '../lib/api'
import { useApi } from '../lib/useApi'

/** Managers oversee every branch, so they choose which one they are looking at. */
export default function BranchPicker({ value, onChange }: { value: number | null; onChange: (id: number) => void }) {
  const { data } = useApi(fetchBranches, 'branches')
  const selected = value ?? data?.[0]?.id ?? ''
  return (
    <label className="inline-flex items-center gap-2 text-sm">
      Branch
      <select id="branch-picker" value={selected} onChange={(e) => onChange(Number(e.target.value))}
        className="rounded-lg border border-gray-300 px-2 py-1">
        {data?.map((b) => (
          <option key={b.id} value={b.id}>{b.name}</option>
        ))}
      </select>
    </label>
  )
}
