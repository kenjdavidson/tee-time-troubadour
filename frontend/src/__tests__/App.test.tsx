import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { waitFor } from '@testing-library/react'
import { Provider } from 'react-redux'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { afterEach, expect, test, vi } from 'vitest'
import App from '../App'
import { makeStore } from '../store'
import Index from '../routes/index'
import Login from '../routes/login'
import Profile from '../routes/profile'

afterEach(() => {
  cleanup()
  vi.unstubAllGlobals()
})

function Location() {
  const { pathname } = useLocation()
  return <span data-testid="location">{pathname}</span>
}

function renderApp(path = '/') {
  return render(
    <Provider store={makeStore()}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route element={<App />}>
            <Route index element={<Index />} />
            <Route path="login" element={<Login />} />
            <Route path="profile" element={<Profile />} />
            <Route path="*" element={<Index />} />
          </Route>
        </Routes>
        <Location />
      </MemoryRouter>
    </Provider>,
  )
}

test('renders the application heading', () => {
  renderApp()
  expect(screen.getByRole('heading', { name: 'Tee Time Troubadour' })).toBeTruthy()
  expect(screen.getByRole('tab', { name: 'Login' }).getAttribute('aria-selected')).toBe('true')
  expect(screen.getByTestId('location').textContent).toBe('/login')
})

test('redirects unauthenticated profile visits to login', () => {
  renderApp('/profile')
  expect(screen.getByTestId('location').textContent).toBe('/login')
  expect(screen.getByRole('heading', { name: 'Sign in' })).toBeTruthy()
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

  fireEvent.change(screen.getByLabelText(/^Email/), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))

  expect(await screen.findByText('golfer@example.com (USER)')).toBeTruthy()
  expect(screen.getByTestId('location').textContent).toBe('/profile')
  expect(fetch).toHaveBeenCalledTimes(2)
  expect(fetch.mock.calls[0][0].url).toContain('/api/login')
  expect(fetch.mock.calls[1][0].headers.get('Authorization')).toBe(['Bearer', 'test-token'].join(' '))
  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
  await waitFor(() => expect(screen.getByRole('heading', { name: 'Sign in' })).toBeTruthy())
  expect(screen.getByTestId('location').textContent).toBe('/login')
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

  fireEvent.click(screen.getByRole('tab', { name: 'Register' }))
  fireEvent.change(screen.getByLabelText(/^Email/), { target: { value: 'new@example.com' } })
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Create account' }))

  expect(await screen.findByText('new@example.com (USER)')).toBeTruthy()
  expect(fetch.mock.calls.map(([request]) => new URL(request.url).pathname)).toEqual([
    '/api/users',
    '/api/login',
    '/api/users/me',
  ])
})

test('allows signing out when the profile fails to load', async () => {
  vi.stubGlobal('fetch', vi.fn()
    .mockResolvedValueOnce(new Response(JSON.stringify({ access_token: 'test-token' }), {
      status: 200, headers: { 'Content-Type': 'application/json' },
    }))
    .mockResolvedValueOnce(new Response('{}', {
      status: 401, headers: { 'Content-Type': 'application/json' },
    })))
  renderApp()
  fireEvent.change(screen.getByLabelText(/^Email/), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: 'long-enough-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  expect(await screen.findByRole('alert')).toBeTruthy()
  expect(screen.getByTestId('location').textContent).toBe('/profile')
  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
  expect(screen.getByTestId('location').textContent).toBe('/login')
})

test('shows an error when login fails', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', {
    status: 401,
    headers: { 'Content-Type': 'application/json' },
  })))
  renderApp()
  fireEvent.change(screen.getByLabelText(/^Email/), { target: { value: 'golfer@example.com' } })
  fireEvent.change(screen.getByLabelText(/^Password/), { target: { value: 'wrong-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Sign in' }))
  expect(await screen.findByRole('alert')).toBeTruthy()
})
