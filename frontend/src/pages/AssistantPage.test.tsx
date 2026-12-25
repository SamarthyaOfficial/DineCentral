import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthProvider } from '../auth/AuthProvider'
import { CartProvider } from '../cart/CartProvider'
import type { AssistantReply } from '../lib/types'
import AssistantPage from './AssistantPage'

const api = vi.hoisted(() => ({ fetchAssistantConditions: vi.fn(), askAssistant: vi.fn() }))
vi.mock('../lib/api', () => api)

const dish = {
  id: 7, name: 'Tomato Soup', description: 'Slow-cooked tomato soup', price: 6.5, vegetarian: true,
  categorySlug: 'starters', categoryName: 'Starters', emoji: '🍅', imageUrl: null, details: null, tasteTags: [],
  reasons: ['Low in sugar', 'Not spicy'],
}
const reply: AssistantReply = {
  reply: 'Here are gentle options.', dishes: [dish], conditions: [{ code: 'DIABETES', label: 'Diabetes' }],
  aiPowered: false, disclaimer: 'Not medical advice. Dish details are estimates.',
}

function renderPage() {
  return render(
    <AuthProvider><CartProvider><MemoryRouter><AssistantPage /></MemoryRouter></CartProvider></AuthProvider>,
  )
}

describe('<AssistantPage />', () => {
  beforeEach(() => {
    api.fetchAssistantConditions.mockResolvedValue([
      { code: 'DIABETES', label: 'Diabetes', description: 'low sugar' },
      { code: 'NUT_ALLERGY', label: 'Nut allergy', description: 'no nuts' },
    ])
    api.askAssistant.mockResolvedValue(reply)
  })
  afterEach(() => {
    cleanup()
    vi.clearAllMocks()
  })

  it('always shows the not-medical-advice notice', async () => {
    renderPage()
    expect(screen.getByRole('note').textContent).toMatch(/Not medical advice/i)
    await waitFor(() => screen.getByLabelText('Diabetes'))
  })

  it('sends the ticked conditions with the question and shows dishes with their reasons', async () => {
    renderPage()
    fireEvent.click(await screen.findByLabelText('Diabetes'))
    fireEvent.change(screen.getByLabelText('Ask the food assistant'), { target: { value: 'what can I eat?' } })
    fireEvent.click(screen.getByRole('button', { name: 'Ask' }))

    await screen.findByText('Here are gentle options.')
    expect(api.askAssistant).toHaveBeenCalledWith([{ role: 'user', content: 'what can I eat?' }], ['DIABETES'])
    expect(screen.getByText('Tomato Soup')).toBeTruthy()
    expect(screen.getByText(/Low in sugar · Not spicy/)).toBeTruthy()
    expect(screen.getByText('Built-in suggestions')).toBeTruthy()
  })

  it('sends earlier turns as context on the next question', async () => {
    renderPage()
    fireEvent.click(await screen.findByRole('button', { name: 'Low-salt dishes please' }))
    await screen.findByText('Here are gentle options.')
    fireEvent.change(screen.getByLabelText('Ask the food assistant'), { target: { value: 'and a drink?' } })
    fireEvent.click(screen.getByRole('button', { name: 'Ask' }))
    await waitFor(() => expect(api.askAssistant).toHaveBeenCalledTimes(2))
    expect(api.askAssistant.mock.calls[1][0]).toEqual([
      { role: 'user', content: 'Low-salt dishes please' },
      { role: 'assistant', content: 'Here are gentle options.' },
      { role: 'user', content: 'and a drink?' },
    ])
  })

  it('shows an error without losing the conversation', async () => {
    api.askAssistant.mockRejectedValueOnce(new Error('Too many questions, please wait'))
    renderPage()
    fireEvent.change(screen.getByLabelText('Ask the food assistant'), { target: { value: 'hello' } })
    fireEvent.click(screen.getByRole('button', { name: 'Ask' }))
    expect((await screen.findByRole('alert')).textContent).toContain('Too many questions')
    expect(screen.getByText('hello')).toBeTruthy()
  })
})
