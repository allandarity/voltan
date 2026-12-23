import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { lookupQuery } from '../api/queries'
import { Button } from './Button'
import { Notice } from './Notice'
import { Poster } from './Poster'
import { RequestButton } from './RequestButton'

/** Paste a link, see which film it means, then request it. */
export function FindAndRequest() {
  const [link, setLink] = useState('')
  const lookup = useQuery(lookupQuery(link))
  return (
    <section className="flex flex-col gap-4">
      <form
        className="flex max-w-2xl flex-wrap items-end gap-2"
        onSubmit={(event) => {
          event.preventDefault()
          setLink(String(new FormData(event.currentTarget).get('link') ?? '').trim())
        }}
      >
        <label className="flex min-w-0 flex-1 basis-64 flex-col gap-1 text-sm text-fog">
          Letterboxd link, or a film title
          <input
            name="link"
            maxLength={300}
            placeholder="letterboxd.com/film/heat-1995"
            className="rounded-md border border-line bg-panel px-3 py-2 text-base text-chalk placeholder:text-fog/60"
          />
        </label>
        <Button type="submit" look="primary">
          Find film
        </Button>
      </form>
      {lookup.isLoading && <p className="text-fog">Looking…</p>}
      {lookup.isError && <Notice tone="error">{lookup.error.message}</Notice>}
      {lookup.data?.length === 0 && <p className="text-fog">No film found. Try its title instead.</p>}
      {lookup.data && lookup.data.length > 0 && (
        <ul aria-label="Films found" className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {lookup.data.slice(0, 6).map(({ film, status }) => (
            <li key={film.tmdbId} className="flex gap-3 rounded-md border border-line p-3">
              <div className="w-16 shrink-0">
                <Poster title="" path={film.posterPath} />
              </div>
              <div className="flex min-w-0 flex-col items-start gap-2">
                <p className="font-semibold">
                  {film.title} <span className="font-normal text-fog">{film.year}</span>
                </p>
                <RequestButton tmdbId={film.tmdbId} title={film.title} status={status} />
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
