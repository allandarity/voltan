import type { ComponentProps } from 'react'

const looks = {
  primary: 'bg-marquee text-night hover:bg-marquee/85',
  quiet: 'border border-line text-chalk hover:border-fog',
}

interface Props extends ComponentProps<'button'> {
  look?: keyof typeof looks
}

export function Button({ look = 'quiet', className = '', type = 'button', ...props }: Props) {
  return (
    <button
      type={type}
      className={`rounded-md px-4 py-2 text-sm font-semibold transition-colors disabled:opacity-50 ${looks[look]} ${className}`}
      {...props}
    />
  )
}
