import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { waitFor } from '@testing-library/react'
import { Provider } from 'react-redux'
import { afterEach, expect, test, vi } from 'vitest'
import App from '../App'
import { makeStore } from '../store'

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

function renderApp() {
  return render(<Provider store={makeStore()}><App /></Provider>)
}

test('renders the application heading', () => {
  renderApp()
  expect(screen.getByRole('heading', { name: 'Tee Time Troubadour' })).toBeTruthy()
})

test('signs in and loads the profile', async () => {
  const fetch = vi.fn()
    .mockResolvedValueOnce(new Response(JSON.stringify({ access_token: 'test-token' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    }))
    .mockResolvedValueOnce(new Response(JSON.stringify({ email: 'golfer@example.com', role: 'USER' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    }))
  vi.stubGlobal('fetch', fetch)
  renderApp()

  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(await screen.findByText('golfer@example.com (USER)')).toBeTruthy()
  expect(fetch).toHaveBeenCalledTimes(2)
  expect(fetch.mock.calls[0][0].url).toContain('/api/login')
  expect(fetch.mock.calls[1][0].headers.get('Authorization')).toBe(['Bearer', 'test-token'].join(' '))
  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
  await waitFor(() => expect(screen.getByRole('heading', { name: 'Sign in' })).toBeTruthy())
})

test('registers before signing in', async () => {
  const fetch = vi.fn()
    .mockResolvedValueOnce(new Response(JSON.stringify({ id: 'profile-id' }), {
      status: 201,
      headers: { 'Content-Type': 'application/json' },
    }))
    .mockResolvedValueOnce(new Response(JSON.stringify({ access_token: 'new-token' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    }))
    .mockResolvedValueOnce(new Response(JSON.stringify({ email: 'new@example.com', role: 'USER' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    }))
  vi.stubGlobal('fetch', fetch)
  renderApp()

  fireEvent.click(screen.getByRole('button', { name: 'Create an account' }))
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'new@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByText('new@example.com (USER)')).toBeTruthy()
  expect(fetch.mock.calls.map(([request]) => new URL(request.url).pathname)).toEqual([
    '/api/users',
    '/api/login',
    '/api/users/me',
  ])
})

test('shows an error when login fails', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', {
    status: 401,
    headers: { 'Content-Type': 'application/json' },
  })))
  renderApp()
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'wrong-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  expect(await screen.findByRole('alert')).toBeTruthy()
})
