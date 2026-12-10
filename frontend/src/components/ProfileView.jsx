function ProfileView({ profile, onSignOut }) {
  return (
    <section>
      <h2>Profile</h2>
      <p>{profile.email} ({profile.role})</p>
      <button type="button" onClick={onSignOut}>Sign out</button>
    </section>
  )
}

export default ProfileView
