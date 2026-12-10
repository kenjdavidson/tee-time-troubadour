import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import App from './App'

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

test('renders the application heading', () => {
  render(<App />)

  expect(screen.getByRole('heading', { name: 'Tee Time Troubadour' })).toBeTruthy()
})

test('signs in and loads the profile', async () => {
  const fetch = vi.fn()
    .mockResolvedValueOnce({ ok: true, json: async () => ({ access_token: 'test-token' }) })
    .mockResolvedValueOnce({ ok: true, json: async () => ({ email: 'golfer@example.com', role: 'USER' }) })
  vi.stubGlobal('fetch', fetch)
  render(<App />)

  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(await screen.findByText('golfer@example.com (USER)')).toBeTruthy()
  expect(fetch).toHaveBeenCalledTimes(2)
  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
  expect(screen.getByRole('heading', { name: 'Sign in' })).toBeTruthy()
})

test('shows an error when login fails', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false }))
  render(<App />)
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'wrong-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('Unable to sign in'))
})
