import CreateProfileView from './components/CreateProfileView'
import ProfileView from './components/ProfileView'
import { useAccount } from './hooks/useAccount'

function App() {
  const { busy, error, profile, authenticate, signOut, clearError } = useAccount()

  return (
    <main>
      <h1>Tee Time Troubadour</h1>
      <p>Tee times, tournaments, and matches.</p>
      {profile ? (
        <ProfileView profile={profile} onSignOut={signOut} />
      ) : (
        <CreateProfileView
          busy={busy}
          error={error}
          onModeChange={clearError}
          onSubmit={authenticate}
        />
      )}
    </main>
  )
}

export default App
