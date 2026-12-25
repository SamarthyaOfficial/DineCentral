import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { Employee } from '../../lib/types'
import EmployeesPage from './EmployeesPage'

const api = vi.hoisted(() => ({ fetchEmployees: vi.fn(), fetchBranches: vi.fn(), createEmployee: vi.fn(), updateEmployee: vi.fn() }))
vi.mock('../../lib/api', () => api)

const cook: Employee = { id: 5, email: 'c@x.com', fullName: 'Casey Cook', role: 'KITCHEN', branchId: 1, phone: null, jobTitle: 'Line cook', hiredOn: '2026-01-01', active: true, clockedIn: true }

describe('<EmployeesPage />', () => {
  beforeEach(() => {
    api.fetchEmployees.mockResolvedValue([cook])
    api.fetchBranches.mockResolvedValue([{ id: 1, name: 'Downtown', address: 'x', phone: null }])
    api.createEmployee.mockResolvedValue({ ...cook, id: 6, fullName: 'New Person' })
    api.updateEmployee.mockResolvedValue({ ...cook, active: false })
  })
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('lists employees with their role, branch and clock status', async () => {
    render(<EmployeesPage />)
    await waitFor(() => expect(screen.getByText('Casey Cook')).toBeTruthy())
    const card = document.querySelector('#employee-5')!
    expect(card.textContent).toContain('Kitchen')
    expect(card.textContent).toContain('Downtown')
    expect(card.textContent).toContain('Clocked in')
  })

  it('creates an account and reminds the manager to hand over the password', async () => {
    render(<EmployeesPage />)
    await waitFor(() => screen.getByText('Casey Cook'))
    fireEvent.change(screen.getByLabelText('Full name'), { target: { value: 'New Person' } })
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'new@x.com' } })
    fireEvent.change(screen.getByLabelText('First password'), { target: { value: 'first-pass-1' } })
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }))

    await waitFor(() => expect(api.createEmployee).toHaveBeenCalled())
    expect(api.createEmployee.mock.calls[0][0]).toMatchObject({ email: 'new@x.com', role: 'KITCHEN', branchId: 1, password: 'first-pass-1' })
    await waitFor(() => expect(screen.getByRole('status').textContent).toContain('Created New Person'))
  })

  it('shows the server error when creation fails', async () => {
    api.createEmployee.mockRejectedValue(new Error('An account with this email already exists'))
    render(<EmployeesPage />)
    await waitFor(() => screen.getByText('Casey Cook'))
    for (const [label, value] of [['Full name', 'A B'], ['Email', 'dup@x.com'], ['First password', 'first-pass-1']]) {
      fireEvent.change(screen.getByLabelText(label), { target: { value } })
    }
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }))
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('already exists'))
  })

  it('deactivates an employee', async () => {
    render(<EmployeesPage />)
    await waitFor(() => screen.getByText('Casey Cook'))
    fireEvent.click(screen.getByRole('button', { name: 'Deactivate' }))
    await waitFor(() => expect(api.updateEmployee).toHaveBeenCalledWith(5, { active: false }))
  })
})
