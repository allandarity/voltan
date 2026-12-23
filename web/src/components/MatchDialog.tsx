import { useQuery } from '@tanstack/react-query'
import { useEffect, useRef, useState } from 'react'
import { filmSearchQuery, useSetMatch } from '../api/queries'
import type { Entry } from '../api/types'
import { Button } from './Button'
import { Notice } from './Notice'

export function MatchDialog({ entry, onClose }: { entry: Entry; onClose: () => void }) {
  const dialog = useRef<HTMLDialogElement>(null)
  const [query, setQuery] = useState(entry.film.title)
  const results = useQuery(filmSearchQuery(query))
  const setMatch = useSetMatch()

  useEffect(() => dialog.current?.showModal(), [])

  return (
    <dialog
      ref={dialog}
      onClose={onClose}
      aria-labelledby="match-title"
      className="m-auto w-full max-w-lg rounded-md border border-line bg-panel p-6 text-chalk backdrop:bg-night/80"
    >
      <h2 id="match-title" className="text-xl font-bold text-balance">
        Which film is {entry.film.title}
        {entry.film.year ? ` (${entry.film.year})` : ''}?
      </h2>
      <form
        className="mt-4 flex gap-2"
        onSubmit={(event) => {
          event.preventDefault()
          setQuery(String(new FormData(event.currentTarget).get('query') ?? ''))
        }}
      >
        <input
          name="query"
          aria-label="Film title"
          defaultValue={entry.film.title}
          className="min-w-0 flex-1 rounded-md border border-line bg-night px-3 py-2"
        />
        <Button type="submit">Search</Button>
      </form>
      <div className="mt-4 flex max-h-80 flex-col gap-2 overflow-y-auto">
        {results.isLoading && <p className="text-fog">Searching…</p>}
        {results.isError && <Notice tone="error">{results.error.message}</Notice>}
        {results.data?.length === 0 && <p className="text-fog">Nothing found. Try the original title.</p>}
        {results.data?.map((film) => (
          <button
            key={film.tmdbId}
            type="button"
            disabled={setMatch.isPending}
            onClick={() => setMatch.mutate({ id: entry.film.id, tmdbId: film.tmdbId }, { onSuccess: onClose })}
            className="rounded-md border border-line px-3 py-2 text-left hover:border-marquee disabled:opacity-50"
          >
            {film.title} <span className="text-fog">{film.year ?? 'Year unknown'}</span>
          </button>
        ))}
        {setMatch.isError && <Notice tone="error">{setMatch.error.message}</Notice>}
      </div>
      <Button className="mt-4" onClick={onClose}>
        Cancel
      </Button>
    </dialog>
  )
}
