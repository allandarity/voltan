import { useRef } from 'react'
import { useImportWatchlist } from '../api/queries'
import type { ImportResult } from '../api/types'
import { Button } from './Button'
import { Notice } from './Notice'

function summary({ films, added, removed, unmatched, lookupsFailed }: ImportResult) {
  const parts = [`${films} ${films === 1 ? 'film' : 'films'} on your watchlist`, `${added} added`, `${removed} removed`]
  if (unmatched > 0) parts.push(`${unmatched} to match by hand`)
  const text = `${parts.join(', ')}.`
  return lookupsFailed > 0 ? `${text} ${lookupsFailed} could not be looked up, so upload again later to retry.` : text
}

export function UploadWatchlist({ first }: { first: boolean }) {
  const input = useRef<HTMLInputElement>(null)
  const upload = useImportWatchlist()
  return (
    <section className="flex flex-col items-start gap-3">
      {first && (
        <p className="max-w-prose text-fog">
          On Letterboxd, go to Settings, then Data, and export your data. Unzip it and upload the file called
          watchlist.csv.
        </p>
      )}
      <input
        ref={input}
        type="file"
        accept=".csv,text/csv"
        aria-label="Watchlist CSV"
        className="sr-only"
        tabIndex={-1}
        onChange={(event) => {
          const file = event.target.files?.[0]
          if (file) upload.mutate(file)
          // Lets the same file be chosen again
          event.target.value = ''
        }}
      />
      <Button look={first ? 'primary' : 'quiet'} disabled={upload.isPending} onClick={() => input.current?.click()}>
        {upload.isPending ? 'Matching your films…' : first ? 'Upload watchlist' : 'Upload a newer watchlist'}
      </Button>
      {upload.isError && <Notice tone="error">{upload.error.message}</Notice>}
      {upload.isSuccess && <Notice tone="success">{summary(upload.data)}</Notice>}
    </section>
  )
}
