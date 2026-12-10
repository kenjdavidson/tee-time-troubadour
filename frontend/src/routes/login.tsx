import { Navigate } from 'react-router'
import { useAccountContext } from '../hooks/useAccountContext'
import LoginPage from '../pages/LoginPage'

export default function Login() {
  const account = useAccountContext()
  if (account.accessToken) return <Navigate to="/profile" replace />
  return (
    <LoginPage
      busy={account.busy}
      error={account.error}
      onSubmit={account.authenticate}
      onModeChange={account.clearError}
    />
  )
}
