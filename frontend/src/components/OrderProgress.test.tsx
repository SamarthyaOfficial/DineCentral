import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import OrderProgress from './OrderProgress'

describe('<OrderProgress />', () => {
  afterEach(cleanup)

  it('marks the current step and earlier steps as done', () => {
    render(<OrderProgress status="PREPARING" />)
    const steps = screen.getAllByRole('listitem')
    expect(steps).toHaveLength(4)
    expect(steps[1].getAttribute('aria-current')).toBe('step')
    expect(steps[0].textContent).toContain('✓')
    expect(steps[2].textContent).toContain('○')
  })

  it('explains an unpaid order instead of showing a progress bar', () => {
    render(<OrderProgress status="PENDING_PAYMENT" />)
    expect(screen.getByText(/Waiting for payment/)).toBeTruthy()
    expect(screen.queryByRole('list')).toBeNull()
  })

  it('shows a cancelled order clearly', () => {
    render(<OrderProgress status="CANCELLED" />)
    expect(screen.getByText(/cancelled/)).toBeTruthy()
  })

  it('shows everything done for a collected order', () => {
    render(<OrderProgress status="COMPLETED" />)
    expect(screen.getAllByRole('listitem')[3].getAttribute('aria-current')).toBe('step')
    expect(screen.getAllByRole('listitem')[0].textContent).toContain('✓')
  })
})
