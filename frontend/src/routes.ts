import { index, route, type RouteConfig } from '@react-router/dev/routes'

export default [
  index('routes/index.tsx'),
  route('login', 'routes/login.tsx'),
  route('profile', 'routes/profile.tsx'),
  route('*', 'routes/index.tsx', { id: 'fallback' }),
] satisfies RouteConfig
