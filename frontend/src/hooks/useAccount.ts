import { useState } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { api, useCurrentUserQuery, useLoginMutation, useRegisterAccountMutation } from '../services/api'
import { clearAccessToken, setAccessToken } from '../services/authSlice'
import type { AppDispatch, RootState } from '../store'

function useAccount() {
  const dispatch = useDispatch<AppDispatch>()
  const accessToken = useSelector((state: RootState) => state.auth.accessToken)
  const [authError, setAuthError] = useState('')
  const [registerAccount, registration] = useRegisterAccountMutation()
  const [login, loginRequest] = useLoginMutation()
  const { data: currentProfile, error: profileError, isFetching: profileLoading } =
    useCurrentUserQuery(undefined, { skip: !accessToken })
  const profile = accessToken ? currentProfile : null
  const error = authError || (profileError ? 'Unable to load your profile. Please try signing in again.' : '')

  async function authenticate(email: string, password: string, registering: boolean) {
    setAuthError('')
    if (registering) {
      try {
        await registerAccount({ email, password }).unwrap()
      } catch {
        setAuthError('Unable to create account. Check your details or sign in.')
        return
      }
    }
    try {
      const { access_token: token } = await login({ email, password }).unwrap()
      dispatch(setAccessToken(token))
    } catch {
      setAuthError('Unable to sign in. Check your email and password.')
    }
  }

  function signOut() {
    dispatch(clearAccessToken())
    dispatch(api.util.resetApiState())
  }

  return {
    authenticate,
    accessToken,
    busy: registration.isLoading || loginRequest.isLoading || profileLoading,
    clearError: () => setAuthError(''),
    error,
    profile,
    signOut,
  }
}

export { useAccount }
