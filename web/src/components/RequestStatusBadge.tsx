import type { RequestStatus } from '../api/types'

const badges: Record<RequestStatus, { label: string; look: string }> = {
  PENDING: { label: 'Waiting for approval', look: 'text-marquee' },
  APPROVED: { label: 'Approved, on its way', look: 'text-chalk' },
  DECLINED: { label: 'Declined', look: 'text-alert' },
  AVAILABLE: { label: 'Available', look: 'text-screen' },
}

export function RequestStatusBadge({ status }: { status: RequestStatus }) {
  return <span className={`text-xs font-bold ${badges[status].look}`}>{badges[status].label}</span>
}
