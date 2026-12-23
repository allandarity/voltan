import type { Meta, StoryObj } from '@storybook/react-vite'
import { Button } from './Button'

const meta = { component: Button, args: { children: 'Upload watchlist' } } satisfies Meta<typeof Button>
export default meta
type Story = StoryObj<typeof meta>

export const Primary: Story = { args: { look: 'primary' } }
export const Quiet: Story = {}
export const Disabled: Story = { args: { look: 'primary', disabled: true } }
