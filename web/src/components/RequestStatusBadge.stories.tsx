import type { Meta, StoryObj } from '@storybook/react-vite'
import { RequestStatusBadge } from './RequestStatusBadge'

const meta = { component: RequestStatusBadge } satisfies Meta<typeof RequestStatusBadge>
export default meta
type Story = StoryObj<typeof meta>

export const Pending: Story = { args: { status: 'PENDING' } }
export const Approved: Story = { args: { status: 'APPROVED' } }
export const Declined: Story = { args: { status: 'DECLINED' } }
export const Available: Story = { args: { status: 'AVAILABLE' } }
