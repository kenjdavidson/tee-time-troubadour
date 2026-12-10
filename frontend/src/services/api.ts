import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react'
import type { RootState } from '../store'

export interface UserProfile {
  id: string
  email: string
  role: 'USER' | 'ADMIN'
}

interface Credentials {
  email: string
  password: string
}

export const api = createApi({
  reducerPath: 'api',
  baseQuery: fetchBaseQuery({
    baseUrl: new URL('/api', globalThis.location?.origin || 'http://localhost').toString(),
    prepareHeaders: (headers, { getState }) => {
      const token = (getState() as RootState).auth.accessToken
      if (token) headers.set('Authorization', ['Bearer', token].join(' '))
      return headers
    },
  }),
  endpoints: (builder) => ({
    registerAccount: builder.mutation<UserProfile, Credentials>({
      query: (body) => ({
        url: '/users',
        method: 'POST',
        body,
      }),
    }),
    login: builder.mutation<{ access_token: string }, Credentials>({
      query: ({ email, password }) => ({
        url: '/login',
        method: 'POST',
        body: { username: email.trim().toLowerCase(), password },
      }),
    }),
    currentUser: builder.query<UserProfile, void>({
      query: () => '/users/me',
    }),
  }),
})

export const {
  useCurrentUserQuery,
  useLoginMutation,
  useRegisterAccountMutation,
} = api
