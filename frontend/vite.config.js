import { reactRouter } from '@react-router/dev/vite'
import { defineConfig } from 'vite'

export default defineConfig(({ mode }) => ({
  plugins: mode === 'test' ? [] : [reactRouter()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
}))
