import { Inter } from 'next/font/google'
import localFont from 'next/font/local'
import './site.css'
import Header from '@/components/site/Header'
import Footer from '@/components/site/Footer'
import { site } from '@/lib/site'
import ThemeScript from '@/components/theme/ThemeScript'

const inter = Inter({ subsets: ['latin'], variable: '--font-inter' })

// Fonte da identidade FARMERS (Big Shoulders Display, licença OFL)
const barlow = localFont({
  src: '../fonts/BigShouldersDisplay.ttf',
  weight: '100 900',
  variable: '--font-barlow',
})

export const metadata = {
  metadataBase: new URL(site.url),
  title: {
    default: `${site.nome} · Basquete em ${site.cidade}/${site.estado}`,
    template: `%s · ${site.nome}`,
  },
  description: site.descricao,
  openGraph: {
    title: site.nome,
    description: site.descricao,
    locale: 'pt_BR',
    type: 'website',
  },
}

export const viewport = {
  themeColor: [
    { media: '(prefers-color-scheme: light)', color: '#0F3D23' },
    { media: '(prefers-color-scheme: dark)', color: '#0A0A0B' },
  ],
  width: 'device-width',
  initialScale: 1,
  viewportFit: 'cover', // usa a tela toda no iPhone com notch (com safe-area no CSS)
}

export default function RootLayout({ children }) {
  return (
    <html lang="pt-BR" className={`${inter.variable} ${barlow.variable}`} suppressHydrationWarning>
      <head>
        <ThemeScript />
      </head>
      <body>
        <Header />
        <main>{children}</main>
        <Footer />
      </body>
    </html>
  )
}
