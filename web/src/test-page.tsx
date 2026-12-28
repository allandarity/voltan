import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { render } from '@testing-library/react'
import type { ReactNode } from 'react'
import { vi } from 'vitest'

/** Renders a page against a fake server, given as "METHOD /path" to answer. A Response is passed on as it is. */
export function renderPage(page: ReactNode, routes: Record<string, (init?: RequestInit) => unknown>) {
  vi.stubGlobal('fetch', async (path: string, init?: RequestInit) => {
    const route = routes[`${init?.method ?? 'GET'} ${path}`]
    if (!route) throw new Error(`Unexpected request: ${init?.method ?? 'GET'} ${path}`)
    const answer = route(init)
    return answer instanceof Response ? answer : Response.json(answer ?? null)
  })
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  render(<QueryClientProvider client={client}>{page}</QueryClientProvider>)
}
