import { useOutletContext } from 'react-router'
import { useAccount } from './useAccount'

export function useAccountContext() {
  return useOutletContext<ReturnType<typeof useAccount>>()
}
