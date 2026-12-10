import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import CreateProfileView from '../CreateProfileView'

afterEach(cleanup)

test('submits sign-in credentials', () => {
  const onSubmit = vi.fn()
  render(<CreateProfileView busy={false} error="" onSubmit={onSubmit} />)
  fireEvent.change(screen.getByLabelText(/^Email/), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(onSubmit).toHaveBeenCalledWith('golfer@example.com', 'long-enough-password', false)
})

test('allows account creation and shows errors', () => {
  const onSubmit = vi.fn()
  const onModeChange = vi.fn()
  render(<CreateProfileView busy={false} error="Could not sign in" onModeChange={onModeChange} onSubmit={onSubmit} />)
  fireEvent.click(screen.getByRole('tab', { name: 'Register' }))

  expect(screen.getByRole('heading', { name: 'Create account' })).toBeTruthy()
  expect(onModeChange).toHaveBeenCalledWith('login', 'register')
  expect((screen.getByLabelText(/^Password/) as HTMLInputElement).minLength).toBe(12)
  expect(screen.getByRole('alert').textContent).toBe('Could not sign in')
  fireEvent.change(screen.getByLabelText(/^Email/), { target: { value: 'new@example.com' } })
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Create account' }))
  expect(onSubmit).toHaveBeenCalledWith('new@example.com', 'long-enough-password', true)
  fireEvent.click(screen.getByRole('tab', { name: 'Login' }))
  expect(onModeChange).toHaveBeenLastCalledWith('register', 'login')
})

test('disables submission while busy', () => {
  render(<CreateProfileView busy error="" onSubmit={vi.fn()} />)
  expect((screen.getByRole('button', { name: 'Sign in' }) as HTMLButtonElement).disabled).toBe(true)
})
