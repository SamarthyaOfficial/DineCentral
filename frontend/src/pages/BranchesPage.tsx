import StatusMessage from '../components/StatusMessage'
import { fetchBranches } from '../lib/api'
import { useApi } from '../lib/useApi'

export default function BranchesPage() {
  const { data, loading, error } = useApi(fetchBranches, 'branches')
  return (
    <div>
      <h1 className="text-2xl font-bold">Our branches</h1>
      <StatusMessage loading={loading} error={error} />
      <ul className="mt-4 grid gap-4 sm:grid-cols-2">
        {data?.map((b) => (
          <li key={b.id}>
            <article id={`branch-${b.id}`} className="card-3d rounded-lg border border-gray-200 p-4">
              <h2 className="font-semibold">{b.name}</h2>
              <p className="text-gray-600">{b.address}</p>
              {b.phone && <p className="text-sm text-gray-600">{b.phone}</p>}
            </article>
          </li>
        ))}
      </ul>
    </div>
  )
}
