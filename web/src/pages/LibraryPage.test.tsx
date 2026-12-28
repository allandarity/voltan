import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { renderPage } from '../test-page'
import { LibraryPage } from './LibraryPage'

const movie = (title: string) => ({ jellyfinId: title, title, year: 1979, tmdbId: 1, imdbId: null })
const me = (admin: boolean) => ({ 'GET /api/me': () => ({ username: 'sam', name: 'Sam', admin }) })
const status = (movieCount: number) => ({ source: 'jellyfin', movieCount, finishedAt: '2026-01-05T10:00:00Z' })

test('lists the films, and only admins can update them', async () => {
  renderPage(<LibraryPage />, {
    ...me(false),
    'GET /api/library/status': () => status(1),
    'GET /api/library/movies': () => [movie('Alien')],
  })
  expect(await screen.findByText('Alien')).toBeInTheDocument()
  expect(await screen.findByText(/1 films, last updated/)).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Update now' })).not.toBeInTheDocument()
})

test('an update shows the new films', async () => {
  let movies = [movie('Alien')]
  renderPage(<LibraryPage />, {
    ...me(true),
    'GET /api/library/status': () => status(movies.length),
    'GET /api/library/movies': () => movies,
    'POST /api/library/sync': () => {
      movies = [movie('Alien'), movie('Stalker')]
      return status(2)
    },
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Update now' }))
  expect(await screen.findByText('Stalker')).toBeInTheDocument()
  await waitFor(() => expect(screen.getByText(/2 films, last updated/)).toBeInTheDocument())
})

test('a failed update keeps the list and says why', async () => {
  renderPage(<LibraryPage />, {
    ...me(true),
    'GET /api/library/status': () => status(1),
    'GET /api/library/movies': () => [movie('Alien')],
    'POST /api/library/sync': () => Response.json({ detail: "Jellyfin can't be reached right now." }, { status: 502 }),
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Update now' }))
  expect(await screen.findByRole('alert')).toHaveTextContent("Jellyfin can't be reached right now.")
  expect(screen.getByText('Alien')).toBeInTheDocument()
})
