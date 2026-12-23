import type { Availability } from '../api/types'

const badges: Record<Availability, { label: string; look: string }> = {
  AVAILABLE: { label: 'Available', look: 'text-screen' },
  MISSING: { label: 'Not available', look: 'bg-marquee px-2 text-night' },
  UNMATCHED: { label: 'Needs matching', look: 'text-alert' },
  UNKNOWN: { label: 'Could not check', look: 'text-fog' },
}

export function AvailabilityBadge({ availability }: { availability: Availability }) {
  const { label, look } = badges[availability]
  return <span className={`inline-block rounded-sm py-0.5 text-xs font-bold ${look}`}>{label}</span>
}
