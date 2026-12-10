import { Box, Container, Paper, Typography } from '@mui/material'
import { Outlet } from 'react-router'
import { useAccount } from './hooks/useAccount'

function App() {
  const account = useAccount()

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
          <Outlet context={account} />
        </Paper>
      </Container>
    </Box>
  )
}

export default App
