import type { Meta, StoryObj } from '@storybook/react-vite'
import { entry } from '../fixtures'
import { FilmCard } from './FilmCard'

const meta = {
  component: FilmCard,
  args: { onFixMatch: () => {} },
  decorators: [(Story) => <div className="w-52">{Story()}</div>],
} satisfies Meta<typeof FilmCard>
export default meta
type Story = StoryObj<typeof meta>

export const Available: Story = { args: { entry: entry('Alien', 'AVAILABLE') } }
export const Missing: Story = { args: { entry: entry('Stalker', 'MISSING') } }
export const Unmatched: Story = { args: { entry: entry('A Film, That Nobody Knows', 'UNMATCHED', 2003) } }
export const LibraryUnreachable: Story = { args: { entry: entry('Heat', 'UNKNOWN', 1995) } }
