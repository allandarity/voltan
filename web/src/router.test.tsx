import { createMemoryHistory, createRouter, RouterProvider } from '@tanstack/react-router'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import { entry } from './fixtures'
import { routeTree } from './router'
import { renderPage } from './test-page'

const routes = (source: string) => ({
  'GET /api/me': () => ({ username: 'sam', name: 'Sam', admin: false }),
  'GET /api/library/status': () => ({ source, movieCount: 1, finishedAt: '2026-01-05T10:00:00Z' }),
  'GET /api/library/movies': () => [],
  'GET /api/requests': () => [],
  'GET /api/watchlist': () => [entry('Alien', 'AVAILABLE'), entry('Stalker', 'MISSING')],
})

function open(address: string, source = 'jellyfin') {
  const router = createRouter({ routeTree, history: createMemoryHistory({ initialEntries: [address] }) })
  renderPage(<RouterProvider router={router} />, routes(source))
  return router
}

test('the filter is kept in the address', async () => {
  const router = open('/?show=missing')
  expect(await screen.findByRole('link', { name: 'Stalker' })).toBeInTheDocument()
  expect(screen.queryByRole('link', { name: 'Alien' })).not.toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: /^Available/ }))
  expect(await screen.findByRole('link', { name: 'Alien' })).toBeInTheDocument()
  expect(router.state.location.search).toEqual({ show: 'available' })
})

test('the header leads to the other pages', async () => {
  open('/')
  await userEvent.click(await screen.findByRole('link', { name: 'Library' }))
  expect(await screen.findByRole('heading', { name: 'Library' })).toBeInTheDocument()
  expect(await screen.findByText('Sam')).toBeInTheDocument()
})

test('says so when the library is only a sample', async () => {
  open('/library', 'sample')
  expect(await screen.findByText(/Showing a sample library/)).toBeInTheDocument()
})
