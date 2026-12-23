import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { requestsQuery, watchlistQuery } from '../api/queries'
import type { Entry } from '../api/types'
import { FilmCard } from '../components/FilmCard'
import { FilterTabs } from '../components/FilterTabs'
import { MatchDialog } from '../components/MatchDialog'
import { Notice } from '../components/Notice'
import { RequestButton } from '../components/RequestButton'
import { UploadWatchlist } from '../components/UploadWatchlist'

export const filters = ['all', 'missing', 'available', 'unmatched'] as const
export type Filter = (typeof filters)[number]

const matches: Record<Filter, (entry: Entry) => boolean> = {
  all: () => true,
  missing: (entry) => entry.availability === 'MISSING',
  available: (entry) => entry.availability === 'AVAILABLE',
  unmatched: (entry) => entry.availability === 'UNMATCHED',
}

const labels: Record<Filter, string> = {
  all: 'All',
  missing: 'Not available',
  available: 'Available',
  unmatched: 'Needs matching',
}

export function WatchlistPage({ filter, onFilter }: { filter: Filter; onFilter: (filter: Filter) => void }) {
  const watchlist = useQuery(watchlistQuery)
  // The watchlist is still useful without it, so a failure only hides the request buttons
  const requests = useQuery(requestsQuery)
  const [fixing, setFixing] = useState<Entry | null>(null)

  if (watchlist.isPending) return <p className="text-fog">Loading your watchlist…</p>
  if (watchlist.isError) return <Notice tone="error">{watchlist.error.message}</Notice>

  const entries = watchlist.data
  const requestStatus = new Map(requests.data?.map((request) => [request.film.tmdbId, request.status]))
  const shown = entries.filter(matches[filter])
  const options = filters.map((value) => ({ value, label: labels[value], count: entries.filter(matches[value]).length }))

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-3xl font-extrabold">Your watchlist</h1>
      <UploadWatchlist first={entries.length === 0} />
      {entries.some((entry) => entry.availability === 'UNKNOWN') && (
        <Notice>The library can't be reached right now, so availability isn't shown.</Notice>
      )}
      {entries.length > 0 && (
        <>
          <FilterTabs options={options} value={filter} onChange={onFilter} />
          {shown.length === 0 ? (
            <p className="text-fog">No films here.</p>
          ) : (
            <ul className="grid grid-cols-2 gap-4 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5">
              {shown.map((entry) => (
                <li key={entry.film.id}>
                  <FilmCard
                    entry={entry}
                    onFixMatch={setFixing}
                    request={
                      requests.data &&
                      entry.film.tmdbId !== null && (
                        <RequestButton
                          tmdbId={entry.film.tmdbId}
                          title={entry.film.title}
                          status={requestStatus.get(entry.film.tmdbId) ?? null}
                        />
                      )
                    }
                  />
                </li>
              ))}
            </ul>
          )}
        </>
      )}
      {fixing && <MatchDialog key={fixing.film.id} entry={fixing} onClose={() => setFixing(null)} />}
    </div>
  )
}
