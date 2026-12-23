import { useRequestFilm } from '../api/queries'
import type { RequestStatus } from '../api/types'
import { Button } from './Button'
import { RequestStatusBadge } from './RequestStatusBadge'

interface Props {
  tmdbId: number
  title: string
  /** Where an existing request stands, or null when there is none. */
  status: RequestStatus | null
}

export function RequestButton({ tmdbId, title, status }: Props) {
  const request = useRequestFilm()
  if (status) return <RequestStatusBadge status={status} />
  return (
    <>
      <Button disabled={request.isPending} aria-label={`Request ${title}`} onClick={() => request.mutate(tmdbId)}>
        {request.isPending ? 'Requesting…' : 'Request'}
      </Button>
      {request.isError && (
        <p role="alert" className="text-xs text-alert">
          {request.error.message}
        </p>
      )}
    </>
  )
}
