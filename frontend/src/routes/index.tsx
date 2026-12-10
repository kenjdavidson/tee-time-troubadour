import { Navigate } from 'react-router'
import { useAccountContext } from '../hooks/useAccountContext'

export default function Index() {
  const { accessToken } = useAccountContext()
  return <Navigate to={accessToken ? '/profile' : '/login'} replace />
}
