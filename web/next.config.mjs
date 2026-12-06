import path from 'node:path'
import { fileURLToPath } from 'node:url'

// Raiz do monorepo: o web importa arquivos de ../shared
const monorepoRoot = path.join(path.dirname(fileURLToPath(import.meta.url)), '..')

// Rotas antigas do app (antes de irem para /app/...): links salvos e
// atalhos instalados continuam funcionando
const legacyAppRoutes = ['dashboard', 'game', 'profile', 'stats', 'training', 'players', 'settings', 'achievements']

/** @type {import('next').NextConfig} */
const nextConfig = {
  turbopack: {
    root: monorepoRoot,
  },
  outputFileTracingRoot: monorepoRoot,
  images: {
    remotePatterns: [
      { protocol: 'https', hostname: 'lh3.googleusercontent.com' },
      { protocol: 'https', hostname: 'res.cloudinary.com' },
      { protocol: 'https', hostname: 'firebasestorage.googleapis.com' },
    ],
  },
  async redirects() {
    return legacyAppRoutes.flatMap((route) => [
      { source: `/${route}`, destination: `/app/${route}`, permanent: false },
      { source: `/${route}/:path*`, destination: `/app/${route}/:path*`, permanent: false },
    ])
  },
};

export default nextConfig;
