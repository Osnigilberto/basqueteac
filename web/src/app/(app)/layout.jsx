  import { Inter } from 'next/font/google'
  import localFont from 'next/font/local'
  import './globals.css'
  import ServiceWorkerRegister from '@/components/ServiceWorkerRegister'
import ThemeScript from '@/components/theme/ThemeScript'
import Sincronizando from '@/components/Sincronizando/Sincronizando'

  const inter = Inter({
    subsets: ['latin'],
    variable: '--font-inter',
  })

  // Tipografia condensada esportiva usada nos títulos e números dos treinos
  // Fonte da identidade FARMERS (Big Shoulders Display, licença OFL)
  const barlowCondensed = localFont({
    src: '../fonts/BigShouldersDisplay.ttf',
    weight: '100 900',
    variable: '--font-display',
  })

  export const metadata = {
    title: 'Antônio Carlos Farmers',
    description: 'App da Associação Antônio Carlos Farmers: treinos, desafios, jogos e estatísticas.',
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
      title: 'Farmers',
    },
  }

  export const viewport = {
    themeColor: [
      { media: '(prefers-color-scheme: light)', color: '#0F3D23' },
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
          <Sincronizando />
        </body>
      </html>
    )
  }