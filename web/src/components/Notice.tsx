import type { ReactNode } from 'react'

const tones = { info: 'border-line text-fog', error: 'border-alert text-alert', success: 'border-screen text-screen' }

export function Notice({ tone = 'info', children }: { tone?: keyof typeof tones; children: ReactNode }) {
  return (
    <p role={tone === 'error' ? 'alert' : 'status'} className={`rounded-md border px-4 py-3 text-sm ${tones[tone]}`}>
      {children}
    </p>
  )
}
