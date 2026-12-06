  import { Inter, Barlow_Condensed } from 'next/font/google'
  import './globals.css'
  import ServiceWorkerRegister from '@/components/ServiceWorkerRegister'
import ThemeScript from '@/components/theme/ThemeScript'

  const inter = Inter({
    subsets: ['latin'],
    variable: '--font-inter',
  })

  // Tipografia condensada esportiva usada nos títulos e números dos treinos
  const barlowCondensed = Barlow_Condensed({
    subsets: ['latin'],
    weight: ['600', '700', '800'],
    variable: '--font-display',
  })

  export const metadata = {
    title: 'BasqueteAC',
    description: 'Estatísticas de basquete, sem complicação — pontos, rebotes, assistências, tocos e roubos, em tempo real.',
    manifest: '/site.webmanifest',
    icons: {
      icon: [
        { url: '/favicon-16x16.png', sizes: '16x16', type: 'image/png' },
        { url: '/favicon-32x32.png', sizes: '32x32', type: 'image/png' },
        { url: '/android-chrome-192x192.png', sizes: '192x192', type: 'image/png' },
        { url: '/android-chrome-512x512.png', sizes: '512x512', type: 'image/png' },
      ],
      apple: '/apple-touch-icon.png',
    },
    appleWebApp: {
      capable: true,
      statusBarStyle: 'black-translucent',
      title: 'BasqueteAC',
    },
  }

  export const viewport = {
    themeColor: [
      { media: '(prefers-color-scheme: light)', color: '#0E3A1E' },
      { media: '(prefers-color-scheme: dark)', color: '#111111' },
    ],
    width: 'device-width',
    initialScale: 1,
  }

  export default function RootLayout({ children }) {
    return (
      <html lang="pt-BR" suppressHydrationWarning>
        <head>
        <ThemeScript />
      </head>
        <body className={`${inter.variable} ${barlowCondensed.variable}`}>
          {children}
          <ServiceWorkerRegister />
        </body>
      </html>
    )
  }