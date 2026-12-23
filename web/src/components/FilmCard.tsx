import type { ReactNode } from 'react'
import type { Entry } from '../api/types'
import { AvailabilityBadge } from './AvailabilityBadge'
import { Button } from './Button'
import { Poster } from './Poster'

interface Props {
  entry: Entry
  onFixMatch: (entry: Entry) => void
  /** Shown below a film that is not available. */
  request?: ReactNode
}

export function FilmCard({ entry, onFixMatch, request }: Props) {
  const { film, availability } = entry
  const missing = availability === 'MISSING'
  return (
    <article className={`flex h-full flex-col gap-3 rounded-md border p-3 ${missing ? 'border-marquee' : 'border-line'}`}>
      <Poster title={film.title} path={film.posterPath} dimmed={missing} />
      <div className="flex flex-1 flex-col items-start gap-1">
        <h3 className="leading-snug font-semibold text-balance">
          <a href={film.letterboxdUri} target="_blank" rel="noreferrer" className="hover:underline">
            {film.title}
          </a>
        </h3>
        <p className="text-sm text-fog">{film.year ?? 'Year unknown'}</p>
        <div className="mt-auto pt-1">
          <AvailabilityBadge availability={availability} />
        </div>
      </div>
      {availability === 'UNMATCHED' && <Button onClick={() => onFixMatch(entry)}>Find this film</Button>}
      {missing && request}
    </article>
  )
}
