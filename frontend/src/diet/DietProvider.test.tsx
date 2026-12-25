import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import DietToggle from '../components/DietToggle'
import { dietParam } from '../lib/diet'
import { DietProvider } from './DietProvider'

function renderToggle() {
  return render(
    <DietProvider>
      <DietToggle />
    </DietProvider>,
  )
}

describe('veg / non-veg filter', () => {
  beforeEach(() => localStorage.clear())
  afterEach(() => {
    cleanup()
    localStorage.clear()
  })

  it('starts on "All" and offers three radio choices', () => {
    renderToggle()
    expect(screen.getAllByRole('radio')).toHaveLength(3)
    expect((screen.getByLabelText(/^All/) as HTMLInputElement).checked).toBe(true)
  })

  it('changes the choice and remembers it', () => {
    renderToggle()
    fireEvent.click(screen.getByLabelText(/Non-veg/))
    expect((screen.getByLabelText(/Non-veg/) as HTMLInputElement).checked).toBe(true)
    expect(localStorage.getItem('dinecentral.diet')).toBe('nonveg')
  })

  it('restores the saved choice', () => {
    localStorage.setItem('dinecentral.diet', 'veg')
    renderToggle()
    expect((screen.getByLabelText(/^🟢 Veg/) as HTMLInputElement).checked).toBe(true)
  })

  it('clears the filter when the selected choice is clicked again', () => {
    renderToggle()
    fireEvent.click(screen.getByLabelText(/Non-veg/))
    expect(localStorage.getItem('dinecentral.diet')).toBe('nonveg')
    fireEvent.click(screen.getByLabelText(/Non-veg/)) // click the already-selected choice
    expect((screen.getByLabelText(/^All/) as HTMLInputElement).checked).toBe(true)
    expect(localStorage.getItem('dinecentral.diet')).toBe('all')
  })

  it('keeps "All" selected when All is clicked again', () => {
    renderToggle()
    fireEvent.click(screen.getByLabelText(/^All/))
    expect((screen.getByLabelText(/^All/) as HTMLInputElement).checked).toBe(true)
  })

  it('ignores a corrupted saved value', () => {
    localStorage.setItem('dinecentral.diet', 'banana')
    renderToggle()
    expect((screen.getByLabelText(/^All/) as HTMLInputElement).checked).toBe(true)
  })

  it('sends nothing to the API for "all"', () => {
    expect(dietParam('all')).toBeUndefined()
    expect(dietParam('veg')).toBe('veg')
    expect(dietParam('nonveg')).toBe('nonveg')
  })
})
