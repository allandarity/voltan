export interface FilterOption<T extends string> {
  value: T
  label: string
  count: number
}

interface Props<T extends string> {
  options: FilterOption<T>[]
  value: T
  onChange: (value: T) => void
}

export function FilterTabs<T extends string>({ options, value, onChange }: Props<T>) {
  return (
    <div role="group" aria-label="Show" className="flex flex-wrap gap-2">
      {options.map((option) => (
        <button
          key={option.value}
          type="button"
          aria-pressed={option.value === value}
          onClick={() => onChange(option.value)}
          className="rounded-md border border-line px-3 py-1.5 text-sm text-fog transition-colors hover:border-fog aria-pressed:border-chalk aria-pressed:text-chalk"
        >
          {option.label} <span className="tabular-nums">{option.count}</span>
        </button>
      ))}
    </div>
  )
}
