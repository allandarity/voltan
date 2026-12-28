import { useDecideRequest, useWithdrawRequest } from '../api/queries'
import type { FilmRequest } from '../api/types'
import { Button } from './Button'
import { Poster } from './Poster'
import { RequestStatusBadge } from './RequestStatusBadge'

function askedBy({ supporters, supporterCount, mine }: FilmRequest) {
  if (supporters) return `Asked for by ${supporters.join(', ')}`
  const others = supporterCount - (mine ? 1 : 0)
  const people = `${others} ${others === 1 ? 'person' : 'people'}`
  if (!mine) return `Asked for by ${people}`
  return others === 0 ? 'Asked for by you' : `Asked for by you and ${people}`
}

export function RequestRow({ request, admin }: { request: FilmRequest; admin: boolean }) {
  const { film, status } = request
  const decide = useDecideRequest()
  const withdraw = useWithdrawRequest()
  const busy = decide.isPending || withdraw.isPending
  const error = decide.error ?? withdraw.error
  return (
    <article className="flex flex-wrap items-center gap-4 py-4">
      <div className="w-14 shrink-0">
        <Poster title="" path={film.posterPath} />
      </div>
      <div className="min-w-0 flex-1 basis-48">
        <h3 className="font-semibold">
          {film.title} <span className="font-normal text-fog">{film.year}</span>
        </h3>
        <p className="text-sm text-fog">
          {askedBy(request)}, {new Date(request.requestedAt).toLocaleDateString()}
        </p>
        <RequestStatusBadge status={status} />
        {error && (
          <p role="alert" className="text-xs text-alert">
            {error.message}
          </p>
        )}
      </div>
      <div className="flex flex-wrap gap-2">
        {admin && (status === 'PENDING' || status === 'DECLINED') && (
          <Button look="primary" disabled={busy} onClick={() => decide.mutate({ tmdbId: film.tmdbId, verdict: 'APPROVE' })}>
            Approve
          </Button>
        )}
        {admin && (status === 'PENDING' || status === 'APPROVED') && (
          <Button disabled={busy} onClick={() => decide.mutate({ tmdbId: film.tmdbId, verdict: 'DECLINE' })}>
            Decline
          </Button>
        )}
        {request.mine && (status === 'PENDING' || status === 'APPROVED') && (
          <Button disabled={busy} onClick={() => withdraw.mutate(film.tmdbId)}>
            Withdraw
          </Button>
        )}
      </div>
    </article>
  )
}
