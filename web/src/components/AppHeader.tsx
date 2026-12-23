import { useMutation, useQuery } from '@tanstack/react-query'
import { Link } from '@tanstack/react-router'
import { signOut } from '../api/client'
import { meQuery } from '../api/queries'
import { Button } from './Button'

const link = 'border-b-2 border-transparent py-1 text-fog hover:text-chalk aria-[current=page]:border-marquee aria-[current=page]:text-chalk'

export function AppHeader() {
  const me = useQuery(meQuery)
  const leave = useMutation({ mutationFn: signOut })
  return (
    <header className="border-b border-line">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 gap-y-3 px-4 py-4">
        <span className="text-lg font-extrabold">Voltan</span>
        <nav className="flex gap-5">
          <Link to="/" className={link}>
            Watchlist
          </Link>
          <Link to="/library" className={link}>
            Library
          </Link>
          <Link to="/requests" className={link}>
            Requests
          </Link>
        </nav>
        <div className="ml-auto flex items-center gap-4">
          <span className="text-sm text-fog">{me.data?.name}</span>
          <Button disabled={leave.isPending} onClick={() => leave.mutate()}>
            Sign out
          </Button>
        </div>
      </div>
    </header>
  )
}
