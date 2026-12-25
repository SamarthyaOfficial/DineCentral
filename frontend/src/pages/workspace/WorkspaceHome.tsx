import StatusMessage from '../../components/StatusMessage'
import { fetchOverview } from '../../lib/api'
import { useApi } from '../../lib/useApi'

const TITLES = { kitchen: 'Kitchen', counter: 'Counter', manager: 'Manager dashboard' } as const

/**
 * Placeholder landing page for a role area. It really calls the role-locked backend address, so
 * the page itself proves the server is enforcing access. Real features move in here later.
 */
export default function WorkspaceHome({ area }: { area: keyof typeof TITLES }) {
  const { data, loading, error } = useApi(() => fetchOverview(area), `overview:${area}`)

  return (
    <div>
      <h1 className="text-2xl font-bold">{TITLES[area]}</h1>
      <StatusMessage loading={loading} error={error} />
      {data && (
        <section id="workspace-overview" className="card-3d mt-4 max-w-xl rounded-lg border border-gray-200 p-4">
          <p className="font-medium">{data.message}</p>
          <p className="mt-2 text-sm text-gray-600">
            {data.branchId !== null ? `Your branch: #${data.branchId}.` : 'You oversee all branches.'}
          </p>
          <p className="mt-3 text-xs text-gray-500">
            This data came from a server address that only your role may open. Try changing the
            URL to another role's area: the server will refuse.
          </p>
        </section>
      )}
    </div>
  )
}
