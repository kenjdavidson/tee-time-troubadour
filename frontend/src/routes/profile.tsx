import { Navigate } from 'react-router'
import { useAccountContext } from '../hooks/useAccountContext'
import ProfilePage from '../pages/ProfilePage'

export default function Profile() {
  const account = useAccountContext()
  if (!account.accessToken) return <Navigate to="/login" replace />
  return (
    <ProfilePage
      profile={account.profile}
      busy={account.busy}
      error={account.error}
      onSignOut={account.signOut}
    />
  )
}
