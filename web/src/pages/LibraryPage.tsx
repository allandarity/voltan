import { useQuery } from '@tanstack/react-query'
import { libraryStatusQuery, meQuery, moviesQuery, useSyncLibrary } from '../api/queries'
import { Button } from '../components/Button'
import { Notice } from '../components/Notice'

export function LibraryPage() {
  const me = useQuery(meQuery)
  const status = useQuery(libraryStatusQuery)
  const movies = useQuery(moviesQuery)
  const sync = useSyncLibrary()

  return (
    <div className="flex flex-col items-start gap-6">
      <h1 className="text-3xl font-extrabold">Library</h1>
      {status.data && (
        <p className="text-fog">
          {status.data.movieCount} films, last updated {new Date(status.data.finishedAt).toLocaleString()}
        </p>
      )}
      {me.data?.admin && (
        <Button disabled={sync.isPending} onClick={() => sync.mutate()}>
          {sync.isPending ? 'Updating…' : 'Update now'}
        </Button>
      )}
      {sync.isError && <Notice tone="error">{sync.error.message}</Notice>}
      {movies.isPending && <p className="text-fog">Loading the library…</p>}
      {movies.isError && <Notice tone="error">{movies.error.message}</Notice>}
      <ul className="w-full divide-y divide-line">
        {movies.data?.map((movie) => (
          <li key={movie.jellyfinId} className="flex justify-between gap-4 py-3">
            <span>{movie.title}</span>
            <span className="text-fog tabular-nums">{movie.year}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
