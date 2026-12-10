import { useState } from 'react'
import CreateProfileView from './components/CreateProfileView'
import ProfileView from './components/ProfileView'

function App() {
  const [profile, setProfile] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function authenticate(email, password, registering) {
    setError('')
    setBusy(true)
    try {
      if (registering) {
        const registration = await fetch('/api/users', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email, password }),
        })
        if (!registration.ok) throw new Error('Unable to create account. Check your details or sign in.')
      }
      const login = await fetch('/api/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: email.trim().toLowerCase(), password }),
      })
      if (!login.ok) throw new Error('Unable to sign in. Check your email and password.')
      const { access_token: token } = await login.json()
      const response = await fetch('/api/users/me', {
        headers: { Authorization: ['Bearer', token].join(' ') },
      })
      if (!response.ok) throw new Error('Unable to load your profile.')
      setProfile(await response.json())
    } catch (err) {
      setError(err.message || 'Unable to connect. Please try again.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main>
      <h1>Tee Time Troubadour</h1>
      <p>Tee times, tournaments, and matches.</p>
      {profile ? (
        <ProfileView profile={profile} onSignOut={() => setProfile(null)} />
      ) : (
        <CreateProfileView
          busy={busy}
          error={error}
          onModeChange={() => setError('')}
          onSubmit={authenticate}
        />
      )}
    </main>
  )
}

export default App
