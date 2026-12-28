import { useQuery } from '@tanstack/react-query'
import { createRootRoute, createRoute, createRouter, Outlet } from '@tanstack/react-router'
import { libraryStatusQuery } from './api/queries'
import { AppHeader } from './components/AppHeader'
import { Notice } from './components/Notice'
import { LibraryPage } from './pages/LibraryPage'
import { RequestsPage } from './pages/RequestsPage'
import { type Filter, filters, WatchlistPage } from './pages/WatchlistPage'

function Layout() {
  const library = useQuery(libraryStatusQuery)
  return (
    <>
      <AppHeader />
      <main className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-8">
        {library.data?.source === 'sample' && (
          <Notice>Showing a sample library. Connect Jellyfin to see what you really have.</Notice>
        )}
        <Outlet />
      </main>
      <footer className="mx-auto max-w-6xl px-4 pb-8 text-xs text-fog">
        This product uses the TMDB API but is not endorsed or certified by TMDB.
      </footer>
    </>
  )
}

const rootRoute = createRootRoute({
  component: Layout,
  notFoundComponent: () => <p className="text-fog">There is no page at this address.</p>,
})

const watchlistRoute = createRoute({
  getParentRoute: () => rootRoute,
  path: '/',
  // The filter lives in the address, so it survives a refresh and can be shared
  validateSearch: (search: Record<string, unknown>): { show?: Filter } => {
    const show = filters.find((filter) => filter === search.show)
    return show && show !== 'all' ? { show } : {}
  },
  component: function Watchlist() {
    const { show = 'all' } = watchlistRoute.useSearch()
    const navigate = watchlistRoute.useNavigate()
    return (
      <WatchlistPage
        filter={show}
        onFilter={(filter) => navigate({ search: filter === 'all' ? {} : { show: filter }, replace: true })}
      />
    )
  },
})

const libraryRoute = createRoute({ getParentRoute: () => rootRoute, path: '/library', component: LibraryPage })

const requestsRoute = createRoute({ getParentRoute: () => rootRoute, path: '/requests', component: RequestsPage })

export const routeTree = rootRoute.addChildren([watchlistRoute, libraryRoute, requestsRoute])

export const router = createRouter({ routeTree })

declare module '@tanstack/react-router' {
  interface Register {
    router: typeof router
  }
}
