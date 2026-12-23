export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message)
  }
}

function csrfToken() {
  const cookie = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))
  return cookie ? decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)) : ''
}

/** Goes through the gateway, which redirects to the login page when there is no session. */
export const session = { signIn: () => window.location.assign('/') }

async function send(path: string, init: RequestInit = {}) {
  const headers = new Headers(init.headers)
  if (init.method && init.method !== 'GET') headers.set('X-XSRF-TOKEN', csrfToken())
  const response = await fetch(path, { ...init, headers })
  if (response.status === 401) {
    session.signIn()
    throw new ApiError(401, 'Your session has ended. Taking you to sign in.')
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new ApiError(response.status, problem?.detail ?? 'Something went wrong. Please try again.')
  }
  return response
}

export async function getJson<T>(path: string): Promise<T> {
  return (await send(path)).json()
}

export async function sendJson(method: 'POST' | 'PUT' | 'DELETE', path: string, body?: unknown) {
  return send(path, {
    method,
    headers: { 'Content-Type': 'application/json' },
    body: body === undefined ? undefined : JSON.stringify(body),
  })
}

export async function uploadFile<T>(path: string, file: File): Promise<T> {
  const body = new FormData()
  body.set('file', file)
  return (await send(path, { method: 'POST', body })).json()
}

export async function signOut() {
  const response = await send('/logout', { method: 'POST' })
  window.location.assign(await response.text())
}
