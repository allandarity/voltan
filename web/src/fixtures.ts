import type { Availability, Entry, FilmRequest } from './api/types'

/** Shared by the tests and Storybook. */
export function entry(title: string, availability: Availability, year = 1979): Entry {
  return {
    availability,
    film: {
      id: title,
      letterboxdUri: 'https://boxd.it/example',
      title,
      year,
      addedOn: '2025-01-04',
      tmdbId: availability === 'UNMATCHED' ? null : 1,
      posterPath: null,
    },
  }
}

export function filmRequest(title: string, overrides: Partial<FilmRequest> = {}): FilmRequest {
  return {
    film: { tmdbId: 1, title, year: 1979, posterPath: null },
    status: 'PENDING',
    requestedAt: '2026-01-05T10:00:00Z',
    mine: false,
    supporterCount: 1,
    supporters: null,
    ...overrides,
  }
}
