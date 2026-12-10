import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react'

export const api = createApi({
  reducerPath: 'api',
  baseQuery: fetchBaseQuery({
    baseUrl: new URL('/api', globalThis.location?.origin || 'http://localhost').toString(),
    prepareHeaders: (headers, { getState }) => {
      const token = getState().auth.accessToken
      if (token) headers.set('Authorization', ['Bearer', token].join(' '))
      return headers
    },
  }),
  endpoints: (builder) => ({
    registerAccount: builder.mutation({
      query: (body) => ({
        url: '/users',
        method: 'POST',
        body,
      }),
    }),
    login: builder.mutation({
      query: ({ email, password }) => ({
        url: '/login',
        method: 'POST',
        body: { username: email.trim().toLowerCase(), password },
      }),
    }),
    currentUser: builder.query({
      query: () => '/users/me',
    }),
  }),
})

export const {
  useCurrentUserQuery,
  useLoginMutation,
  useRegisterAccountMutation,
} = api
