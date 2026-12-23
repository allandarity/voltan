interface Props {
  title: string
  path: string | null
  dimmed?: boolean
}

/** Falls back to the title when there is no artwork. */
export function Poster({ title, path, dimmed = false }: Props) {
  return (
    <div className={`aspect-2/3 overflow-hidden rounded-sm bg-panel ${dimmed ? 'opacity-55' : ''}`}>
      {path ? (
        <img src={`https://image.tmdb.org/t/p/w342${path}`} alt="" loading="lazy" className="size-full object-cover" />
      ) : (
        <div aria-hidden className="flex size-full items-end p-3 text-lg leading-tight font-bold text-balance text-fog">
          {title}
        </div>
      )}
    </div>
  )
}
