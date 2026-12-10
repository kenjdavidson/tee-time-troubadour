import { reactRouter } from '@react-router/dev/vite'
import { env } from 'node:process'
import { defineConfig } from 'vite'

export default defineConfig(({ mode }) => ({
  plugins: mode === 'test' ? [] : [reactRouter()],
  server: {
    allowedHosts: env.CODESPACE_NAME && env.GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN
      ? [`${env.CODESPACE_NAME}-5173.${env.GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN}`]
      : [],
    strictPort: !!env.CODESPACE_NAME,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
}))
