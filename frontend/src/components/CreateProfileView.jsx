import { useState } from 'react'

function CreateProfileView({ busy, error, onSubmit, onModeChange = () => {} }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [registering, setRegistering] = useState(false)

  function submit(event) {
    event.preventDefault()
    onSubmit(email, password, registering)
    setPassword('')
  }

  function changeMode() {
    const previousMode = registering ? 'register' : 'login'
    const nextMode = registering ? 'login' : 'register'
    setRegistering(!registering)
    onModeChange(previousMode, nextMode)
  }

  return (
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
      <button type="button" onClick={changeMode}>
        {registering ? 'Already have an account? Sign in' : 'Create an account'}
      </button>
    </section>
  )
}

export default CreateProfileView
