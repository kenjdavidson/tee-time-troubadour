// @vitest-environment node
import { afterEach, expect, test, vi } from 'vitest'
import config from '../../vite.config.js'

afterEach(() => {
  vi.unstubAllEnvs()
})

test('allows only the current forwarded Codespaces hostname', () => {
  vi.stubEnv('CODESPACE_NAME', 'example-codespace')
  vi.stubEnv('GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN', 'app.github.dev')
  const server = config({ mode: 'test' }).server

  expect(server.allowedHosts).toEqual(['example-codespace-5173.app.github.dev'])
  expect(server.strictPort).toBe(true)
})

test('keeps the default host restrictions outside Codespaces', () => {
  vi.stubEnv('CODESPACE_NAME', '')
  vi.stubEnv('GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN', '')
  const server = config({ mode: 'test' }).server

  expect(server.allowedHosts).toEqual([])
  expect(server.strictPort).toBe(false)
})
