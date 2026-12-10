import { configureStore } from '@reduxjs/toolkit'
import { api } from './services/api'
import authReducer from './services/authSlice'

export const makeStore = () => configureStore({
  reducer: {
    auth: authReducer,
    [api.reducerPath]: api.reducer,
  },
  middleware: (getDefaultMiddleware) => getDefaultMiddleware().concat(api.middleware),
})

export const store = makeStore()

export type RootState = ReturnType<typeof store.getState>
export type AppDispatch = typeof store.dispatch
