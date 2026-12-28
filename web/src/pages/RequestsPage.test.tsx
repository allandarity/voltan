import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, test } from 'vitest'
import type { FilmRequest } from '../api/types'
import { filmRequest } from '../fixtures'
import { renderPage } from '../test-page'
import { RequestsPage } from './RequestsPage'

const me = (admin: boolean) => ({ 'GET /api/me': () => ({ username: 'sam', name: 'Sam', admin }) })

test('a pasted link is looked up, confirmed and requested', async () => {
  let queue: FilmRequest[] = []
  const lookup = 'GET /api/requests/lookup?link=https%3A%2F%2Fletterboxd.com%2Ffilm%2Fstalker%2F'
  renderPage(<RequestsPage />, {
    ...me(false),
    'GET /api/requests': () => queue,
    [lookup]: () => [{ film: filmRequest('Stalker').film, status: queue[0]?.status ?? null }],
    'POST /api/requests': () => {
      queue = [filmRequest('Stalker', { mine: true })]
      return { outcome: 'REQUESTED' }
    },
  })
  await userEvent.type(screen.getByLabelText(/Letterboxd link/), 'https://letterboxd.com/film/stalker/')
  await userEvent.click(screen.getByRole('button', { name: 'Find film' }))
  await userEvent.click(await screen.findByRole('button', { name: 'Request Stalker' }))
  expect(await screen.findByText(/Asked for by you/)).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Approve' })).not.toBeInTheDocument()
})

test('an admin sees who asked and can approve', async () => {
  let status: FilmRequest['status'] = 'PENDING'
  let sent: unknown
  renderPage(<RequestsPage />, {
    ...me(true),
    'GET /api/requests': () => [filmRequest('Stalker', { status, supporterCount: 2, supporters: ['Sam', 'Alex'] })],
    'PUT /api/requests/1/decision': (init) => {
      sent = JSON.parse(String(init?.body))
      status = 'APPROVED'
    },
  })
  expect(await screen.findByText(/Asked for by Sam, Alex/)).toBeInTheDocument()
  await userEvent.click(await screen.findByRole('button', { name: 'Approve' }))
  expect(await screen.findByText('Approved, on its way')).toBeInTheDocument()
  expect(sent).toEqual({ verdict: 'APPROVE' })
})

test('people can withdraw their own request', async () => {
  let queue = [filmRequest('Stalker', { mine: true, supporterCount: 3 })]
  renderPage(<RequestsPage />, {
    ...me(false),
    'GET /api/requests': () => queue,
    'DELETE /api/requests/1/mine': () => {
      queue = []
    },
  })
  expect(await screen.findByText(/Asked for by you and 2 people/)).toBeInTheDocument()
  await userEvent.click(screen.getByRole('button', { name: 'Withdraw' }))
  await waitFor(() => expect(screen.getByText(/Nothing has been requested/)).toBeInTheDocument())
})

test('a declined film explains why it cannot be requested again', async () => {
  renderPage(<RequestsPage />, {
    ...me(false),
    'GET /api/requests': () => [],
    'GET /api/requests/lookup?link=stalker': () => [{ film: filmRequest('Stalker').film, status: null }],
    'POST /api/requests': () =>
      Response.json({ detail: 'Stalker was asked for before and declined.' }, { status: 409 }),
  })
  await userEvent.type(screen.getByLabelText(/Letterboxd link/), 'stalker')
  await userEvent.click(screen.getByRole('button', { name: 'Find film' }))
  await userEvent.click(await screen.findByRole('button', { name: 'Request Stalker' }))
  expect(await screen.findByRole('alert')).toHaveTextContent('asked for before and declined')
})

test('a declined request cannot be withdrawn', async () => {
  renderPage(<RequestsPage />, {
    ...me(false),
    'GET /api/requests': () => [filmRequest('Stalker', { mine: true, status: 'DECLINED' })],
  })
  expect(await screen.findByText('Declined')).toBeInTheDocument()
  expect(screen.queryByRole('button', { name: 'Withdraw' })).not.toBeInTheDocument()
})
