import { useQuery } from '@tanstack/react-query'
import { meQuery, requestsQuery } from '../api/queries'
import { FindAndRequest } from '../components/FindAndRequest'
import { Notice } from '../components/Notice'
import { RequestRow } from '../components/RequestRow'

export function RequestsPage() {
  const me = useQuery(meQuery)
  const requests = useQuery(requestsQuery)
  return (
    <div className="flex flex-col gap-8">
      <h1 className="text-3xl font-extrabold">Requests</h1>
      <FindAndRequest />
      <section className="flex flex-col gap-2">
        <h2 className="text-xl font-bold">Queue</h2>
        {requests.isPending && <p className="text-fog">Loading requests…</p>}
        {requests.isError && <Notice tone="error">{requests.error.message}</Notice>}
        {requests.data?.length === 0 && (
          <p className="text-fog">Nothing has been requested yet. Find a film above to ask for it.</p>
        )}
        <ul className="divide-y divide-line">
          {requests.data?.map((request) => (
            <li key={request.film.tmdbId}>
              <RequestRow request={request} admin={me.data?.admin ?? false} />
            </li>
          ))}
        </ul>
      </section>
    </div>
  )
}
