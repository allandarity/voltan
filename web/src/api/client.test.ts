import { afterEach, expect, test, vi } from 'vitest'
import { getJson, sendJson, session, signOut } from './client'

function respond(status: number, body: unknown) {
  const fetch = vi.fn(async (_path: string, _init?: RequestInit) => Response.json(body, { status }))
  vi.stubGlobal('fetch', fetch)
  return fetch
}

afterEach(() => {
  document.cookie = 'XSRF-TOKEN=; max-age=0'
  vi.restoreAllMocks()
})

test('changes carry the CSRF token', async () => {
  document.cookie = 'XSRF-TOKEN=abc'
  const fetch = respond(200, {})
  await sendJson('PUT', '/api/x', { a: 1 })
  expect(new Headers(fetch.mock.calls[0]?.[1]?.headers).get('X-XSRF-TOKEN')).toBe('abc')
})

test('an ended session goes back to sign in', async () => {
  const signIn = vi.spyOn(session, 'signIn').mockImplementation(() => {})
  respond(401, null)
  await expect(getJson('/api/x')).rejects.toThrow('session has ended')
  expect(signIn).toHaveBeenCalled()
})

test('errors use the explanation from the server', async () => {
  respond(400, { detail: 'There are no films in this file.' })
  await expect(getJson('/api/x')).rejects.toThrow('There are no films in this file.')
})

test('an error without an explanation still says something', async () => {
  vi.stubGlobal('fetch', async () => new Response('<html>', { status: 500 }))
  await expect(getJson('/api/x')).rejects.toThrow('Something went wrong')
})

test('signing out continues at the address from the server', async () => {
  const assign = vi.fn()
  vi.stubGlobal('window', { location: { assign } })
  vi.stubGlobal('fetch', async () => new Response('http://localhost/auth/logout'))
  await signOut()
  expect(assign).toHaveBeenCalledWith('http://localhost/auth/logout')
})
