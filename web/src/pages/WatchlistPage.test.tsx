import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { expect, test } from 'vitest'
import type { Entry } from '../api/types'
import { entry, filmRequest } from '../fixtures'
import { renderPage } from '../test-page'
import { type Filter, WatchlistPage } from './WatchlistPage'

function Page() {
  const [filter, setFilter] = useState<Filter>('all')
  return <WatchlistPage filter={filter} onFilter={setFilter} />
}

const open = (routes: Parameters<typeof renderPage>[1]) => renderPage(<Page />, { 'GET /api/requests': () => [], ...routes })

test('marks films that are not available and filters down to them', async () => {
  open({ 'GET /api/watchlist': () => [entry('Alien', 'AVAILABLE'), entry('Stalker', 'MISSING')] })
  const stalker = (await screen.findByRole('link', { name: 'Stalker' })).closest('article')
  expect(stalker).toHaveTextContent('Not available')

  await userEvent.click(screen.getByRole('button', { name: 'Not available 1' }))
  expect(screen.queryByRole('link', { name: 'Alien' })).not.toBeInTheDocument()
  expect(screen.getByRole('link', { name: 'Stalker' })).toBeInTheDocument()
})

test('uploading a watchlist shows the films and a summary', async () => {
  let films: Entry[] = []
  open({
    'GET /api/watchlist': () => films,
    'POST /api/watchlist/import': () => {
      films = [entry('Stalker', 'MISSING')]
      return { films: 1, added: 1, removed: 0, unmatched: 0, lookupsFailed: 0 }
    },
  })
  await screen.findByRole('button', { name: 'Upload watchlist' })
  await userEvent.upload(screen.getByLabelText('Watchlist CSV'), new File(['x'], 'watchlist.csv', { type: 'text/csv' }))
  expect(await screen.findByRole('link', { name: 'Stalker' })).toBeInTheDocument()
  expect(screen.getByRole('status')).toHaveTextContent('1 film on your watchlist, 1 added, 0 removed.')
})

test('an unmatched film can be matched by hand', async () => {
  let current = entry('Solaris', 'UNMATCHED')
  let sent: unknown
  open({
    'GET /api/watchlist': () => [current],
    'GET /api/watchlist/films?query=Solaris': () => [
      { tmdbId: 593, title: 'Solaris', originalTitle: null, year: 1972, posterPath: null },
    ],
    'PUT /api/watchlist/Solaris/match': (init) => {
      sent = JSON.parse(String(init?.body))
      current = entry('Solaris', 'AVAILABLE')
    },
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Find this film' }))
  await userEvent.click(await screen.findByRole('button', { name: 'Solaris 1972' }))
  await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument())
  expect(sent).toEqual({ tmdbId: 593 })
  expect(await screen.findByText('Available', { selector: 'span' })).toBeInTheDocument()
})

test('says so when the library cannot be reached', async () => {
  open({ 'GET /api/watchlist': () => [entry('Alien', 'UNKNOWN')] })
  expect(await screen.findByText(/library can't be reached/)).toBeInTheDocument()
})

test('a missing film can be requested from the watchlist', async () => {
  let requested = false
  open({
    'GET /api/watchlist': () => [entry('Alien', 'AVAILABLE'), entry('Stalker', 'MISSING')],
    'GET /api/requests': () => (requested ? [filmRequest('Stalker', { mine: true })] : []),
    'POST /api/requests': () => {
      requested = true
      return { outcome: 'REQUESTED' }
    },
  })
  await userEvent.click(await screen.findByRole('button', { name: 'Request Stalker' }))
  expect(await screen.findByText('Waiting for approval')).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Request Alien' })).not.toBeInTheDocument()
})

test('a bad file is explained, and the list stays', async () => {
  open({
    'GET /api/watchlist': () => [entry('Alien', 'AVAILABLE')],
    'POST /api/watchlist/import': () =>
      Response.json({ detail: 'There are no films in this file.' }, { status: 400 }),
  })
  await screen.findByRole('link', { name: 'Alien' })
  await userEvent.upload(screen.getByLabelText('Watchlist CSV'), new File(['x'], 'x.csv', { type: 'text/csv' }))
  expect(await screen.findByRole('alert')).toHaveTextContent('There are no films in this file.')
  expect(screen.getByRole('link', { name: 'Alien' })).toBeInTheDocument()
})

test('films that could not be looked up are mentioned after an upload', async () => {
  open({
    'GET /api/watchlist': () => [entry('Alien', 'UNMATCHED')],
    'POST /api/watchlist/import': () => ({ films: 2, added: 2, removed: 0, unmatched: 1, lookupsFailed: 1 }),
  })
  await screen.findByRole('link', { name: 'Alien' })
  await userEvent.upload(screen.getByLabelText('Watchlist CSV'), new File(['x'], 'x.csv', { type: 'text/csv' }))
  expect(await screen.findByRole('status')).toHaveTextContent(
    '2 films on your watchlist, 2 added, 0 removed, 1 to match by hand. 1 could not be looked up',
  )
})
