import { useState } from 'react'

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [registering, setRegistering] = useState(false)
  const [profile, setProfile] = useState(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event) {
    event.preventDefault()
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
      const login = await fetch('/login', {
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
      setPassword('')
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
        <section>
          <h2>Profile</h2>
          <p>{profile.email} ({profile.role})</p>
          <button type="button" onClick={() => setProfile(null)}>Sign out</button>
        </section>
      ) : (
        <section>
          <h2>{registering ? 'Create account' : 'Sign in'}</h2>
          <form onSubmit={submit}>
            <label>
              Email
              <input type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
            </label>
            <label>
              Password
              <input type="password" autoComplete={registering ? 'new-password' : 'current-password'} required minLength={registering ? 12 : undefined} value={password} onChange={(event) => setPassword(event.target.value)} />
            </label>
            <button type="submit" disabled={busy}>{registering ? 'Create account' : 'Sign in'}</button>
          </form>
          {error && <p role="alert">{error}</p>}
          <button type="button" onClick={() => { setRegistering(!registering); setError('') }}>
            {registering ? 'Already have an account? Sign in' : 'Create an account'}
          </button>
        </section>
      )}
    </main>
  )
}

export default App
