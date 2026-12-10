import { Alert, Button, CircularProgress } from '@mui/material'
import ProfileView from '../components/ProfileView'
import type { UserProfile } from '../services/api'

interface Props {
  profile: UserProfile | null | undefined
  busy: boolean
  error: string
  onSignOut: () => void
}

function ProfilePage({ profile, busy, error, onSignOut }: Props) {
  if (profile) return <ProfileView profile={profile} onSignOut={onSignOut} />

  return (
    <section>
      {busy && <CircularProgress aria-label="Loading profile" />}
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Button type="button" onClick={onSignOut}>Sign out</Button>
    </section>
  )
}

export default ProfilePage
