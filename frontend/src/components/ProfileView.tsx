import { Button, Typography } from '@mui/material'
import type { UserProfile } from '../services/api'

interface Props {
  profile: UserProfile
  onSignOut: () => void
}

function ProfileView({ profile, onSignOut }: Props) {
  return (
    <section>
      <Typography component="h2" variant="h5" gutterBottom>Profile</Typography>
      <Typography sx={{ mb: 2 }}>{profile.email} ({profile.role})</Typography>
      <Button type="button" variant="outlined" onClick={onSignOut}>Sign out</Button>
    </section>
  )
}

export default ProfileView
