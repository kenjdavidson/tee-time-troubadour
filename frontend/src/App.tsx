import { Box, Container, Paper, Typography } from '@mui/material'
import { Navigate, Route, Routes } from 'react-router-dom'
import { useAccount } from './hooks/useAccount'
import LoginPage from './pages/LoginPage'
import ProfilePage from './pages/ProfilePage'

function App() {
  const account = useAccount()
  const destination = account.accessToken ? '/profile' : '/login'

  return (
    <Box
      component="main"
      sx={{ minHeight: '100vh', display: 'flex', alignItems: 'center', py: 4 }}
    >
      <Container maxWidth="sm">
        <Paper elevation={2} sx={{ p: { xs: 3, sm: 4 } }}>
          <Typography component="h1" variant="h4" align="center" gutterBottom>
            Tee Time Troubadour
          </Typography>
          <Routes>
            <Route
              path="/login"
              element={account.accessToken
                ? <Navigate to="/profile" replace />
                : <LoginPage
                    busy={account.busy}
                    error={account.error}
                    onSubmit={account.authenticate}
                    onModeChange={account.clearError}
                  />}
            />
            <Route
              path="/profile"
              element={account.accessToken
                ? <ProfilePage
                    profile={account.profile}
                    busy={account.busy}
                    error={account.error}
                    onSignOut={account.signOut}
                  />
                : <Navigate to="/login" replace />}
            />
            <Route path="*" element={<Navigate to={destination} replace />} />
          </Routes>
        </Paper>
      </Container>
    </Box>
  )
}

export default App
