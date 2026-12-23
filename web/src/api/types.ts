export type Availability = 'AVAILABLE' | 'MISSING' | 'UNMATCHED' | 'UNKNOWN'

export interface Entry {
  film: {
    id: string
    letterboxdUri: string
    title: string
    year: number | null
    addedOn: string | null
    tmdbId: number | null
    posterPath: string | null
  }
  availability: Availability
}

export interface Film {
  tmdbId: number
  title: string
  originalTitle: string | null
  year: number | null
  posterPath: string | null
}

export type RequestStatus = 'PENDING' | 'APPROVED' | 'DECLINED' | 'AVAILABLE'

export interface RequestFilm {
  tmdbId: number
  title: string
  year: number | null
  posterPath: string | null
}

export interface FilmRequest {
  film: RequestFilm
  status: RequestStatus
  requestedAt: string
  mine: boolean
  supporterCount: number
  /** Only sent to admins. */
  supporters: string[] | null
}

/** Status is null when the film can be requested. */
export interface Candidate {
  film: RequestFilm
  status: RequestStatus | null
}

export type RequestOutcome = 'REQUESTED' | 'JOINED' | 'ALREADY_AVAILABLE'

export interface Movie {
  jellyfinId: string
  title: string
  year: number | null
  tmdbId: number | null
}

export interface ImportResult {
  films: number
  added: number
  removed: number
  unmatched: number
  lookupsFailed: number
}

export interface LibraryStatus {
  source: string
  movieCount: number
  finishedAt: string
}

export interface Me {
  username: string
  name: string
  admin: boolean
}
