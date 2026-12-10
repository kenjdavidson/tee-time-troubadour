import { Alert, Box, Button, Tab, Tabs, TextField, Typography } from '@mui/material'
import { useState, type FormEvent } from 'react'

type Mode = 'login' | 'register'

interface Props {
  busy: boolean
  error: string
  onSubmit: (email: string, password: string, registering: boolean) => void
  onModeChange?: (previousMode: Mode, nextMode: Mode) => void
}

function CreateProfileView({ busy, error, onSubmit, onModeChange = () => {} }: Props) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [mode, setMode] = useState<Mode>('login')
  const registering = mode === 'register'

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    onSubmit(email, password, registering)
    setPassword('')
  }

  function changeMode(nextMode: Mode) {
    if (mode === nextMode) return
    onModeChange(mode, nextMode)
    setMode(nextMode)
  }

  return (
    <section>
      <Tabs
        value={mode}
        onChange={(_, value: Mode) => changeMode(value)}
        variant="fullWidth"
        aria-label="Account options"
      >
        <Tab value="login" label="Login" />
        <Tab value="register" label="Register" />
      </Tabs>
      <Typography component="h2" variant="h5" sx={{ mt: 3 }}>
        {registering ? 'Create account' : 'Sign in'}
      </Typography>
      <Box
        component="form"
        onSubmit={submit}
        sx={{ display: 'grid', gap: 2, mt: 2 }}
      >
        <TextField
          label="Email"
          type="email"
          autoComplete="email"
          required
          value={email}
          onChange={(event) => setEmail(event.target.value)}
        />
        <TextField
          label="Password"
          type="password"
          autoComplete={registering ? 'new-password' : 'current-password'}
          required
          slotProps={{ htmlInput: { minLength: registering ? 12 : undefined } }}
          value={password}
          onChange={(event) => setPassword(event.target.value)}
        />
        <Button
          type="submit"
          variant="contained"
          disabled={busy}
        >
          {registering ? 'Create account' : 'Sign in'}
        </Button>
      </Box>
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}
    </section>
  )
}

export default CreateProfileView
