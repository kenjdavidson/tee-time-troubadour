import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import ProfileView from '../ProfileView'

afterEach(cleanup)

test('shows profile details and signs out', () => {
  const onSignOut = vi.fn()
  render(<ProfileView profile={{ id: 'profile-id', email: 'golfer@example.com', role: 'USER' }} onSignOut={onSignOut} />)

  expect(screen.getByRole('heading', { name: 'Profile' })).toBeTruthy()
  expect(screen.getByText('golfer@example.com (USER)')).toBeTruthy()
  fireEvent.click(screen.getByRole('button', { name: 'Sign out' }))
  expect(onSignOut).toHaveBeenCalledOnce()
})
