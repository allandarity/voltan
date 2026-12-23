import { queryOptions, useMutation, useQueryClient } from '@tanstack/react-query'
import { getJson, sendJson, uploadFile } from './client'
import type {
  Candidate,
  Entry,
  Film,
  FilmRequest,
  ImportResult,
  LibraryStatus,
  Me,
  Movie,
  RequestOutcome,
} from './types'

export const meQuery = queryOptions({
  queryKey: ['me'],
  queryFn: () => getJson<Me>('/api/me'),
  staleTime: Infinity,
})

export const watchlistQuery = queryOptions({
  queryKey: ['watchlist'],
  queryFn: () => getJson<Entry[]>('/api/watchlist'),
})

export const libraryStatusQuery = queryOptions({
  queryKey: ['library', 'status'],
  queryFn: () => getJson<LibraryStatus>('/api/library/status'),
})

export const moviesQuery = queryOptions({
  queryKey: ['library', 'movies'],
  queryFn: () => getJson<Movie[]>('/api/library/movies'),
})

export const filmSearchQuery = (query: string) =>
  queryOptions({
    queryKey: ['films', query],
    queryFn: () => getJson<Film[]>(`/api/watchlist/films?${new URLSearchParams({ query })}`),
    enabled: query.trim() !== '',
  })

export function useImportWatchlist() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: (file: File) => uploadFile<ImportResult>('/api/watchlist/import', file),
    onSuccess: () => client.invalidateQueries({ queryKey: watchlistQuery.queryKey }),
  })
}

export function useSetMatch() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: ({ id, tmdbId }: { id: string; tmdbId: number }) =>
      sendJson('PUT', `/api/watchlist/${id}/match`, { tmdbId }),
    onSuccess: () => client.invalidateQueries({ queryKey: watchlistQuery.queryKey }),
  })
}

export function useSyncLibrary() {
  const client = useQueryClient()
  return useMutation({
    mutationFn: () => sendJson('POST', '/api/library/sync'),
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: ['library'] }),
        client.invalidateQueries({ queryKey: watchlistQuery.queryKey }),
      ]),
  })
}

export const requestsQuery = queryOptions({
  queryKey: ['requests', 'list'],
  queryFn: () => getJson<FilmRequest[]>('/api/requests'),
})

export const lookupQuery = (link: string) =>
  queryOptions({
    queryKey: ['requests', 'lookup', link],
    queryFn: () => getJson<Candidate[]>(`/api/requests/lookup?${new URLSearchParams({ link })}`),
    enabled: link.trim() !== '',
  })

function useRequestChange<Input, Output>(mutationFn: (input: Input) => Promise<Output>) {
  const client = useQueryClient()
  return useMutation({ mutationFn, onSettled: () => client.invalidateQueries({ queryKey: ['requests'] }) })
}

export const useRequestFilm = () =>
  useRequestChange(async (tmdbId: number) => {
    const response = await sendJson('POST', '/api/requests', { tmdbId })
    return ((await response.json()) as { outcome: RequestOutcome }).outcome
  })

export const useWithdrawRequest = () =>
  useRequestChange((tmdbId: number) => sendJson('DELETE', `/api/requests/${tmdbId}/mine`))

export const useDecideRequest = () =>
  useRequestChange(({ tmdbId, verdict }: { tmdbId: number; verdict: 'APPROVE' | 'DECLINE' }) =>
    sendJson('PUT', `/api/requests/${tmdbId}/decision`, { verdict }),
  )
