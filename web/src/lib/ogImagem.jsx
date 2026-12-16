/* eslint-disable @next/next/no-img-element -- o next/og (Satori) só aceita <img> */
// Prévia do link (WhatsApp, Instagram, Facebook): escudo "Vale em Movimento" +
// o título da página. Cada página do site tem um opengraph-image.jsx que chama esta função.
import { readFile } from 'node:fs/promises'
import { join } from 'node:path'
import { ImageResponse } from 'next/og'

export const ogTamanho = { width: 1200, height: 630 }
export const ogTipo = 'image/png'

const VERDE = '#0F3D23'
const VERMELHO = '#C8102E'
const CREME = '#F4EAD2'

export async function gerarOg({ titulo, subtitulo }) {
  const escudo = await readFile(join(process.cwd(), 'public/img/escudo-negativo.png'))
  const src = `data:image/png;base64,${escudo.toString('base64')}`
  // Mesma fonte dos títulos do site (Barlow Condensed, licença OFL)
  const [f600, f800] = await Promise.all([600, 800].map((w) => readFile(join(process.cwd(), `src/lib/fontes/BarlowCondensed-${w}.ttf`))))
  return new ImageResponse(
    (
      <div style={{ width: '100%', height: '100%', display: 'flex', flexDirection: 'column', background: `linear-gradient(135deg, #17502C 0%, ${VERDE} 55%, #082714 100%)`, color: CREME }}>
        <div style={{ display: 'flex', height: 14, background: VERMELHO }} />
        <div style={{ flex: 1, display: 'flex', alignItems: 'center', padding: '0 72px', gap: 64 }}>
          <img src={src} width={455} height={500} alt="" />
          <div style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
            <div style={{ display: 'flex', fontFamily: 'Barlow', fontSize: 32, fontWeight: 600, letterSpacing: 6, opacity: 0.75 }}>ANTÔNIO CARLOS FARMERS</div>
            <div style={{ display: 'flex', fontFamily: 'Barlow', fontSize: titulo.length > 22 ? 92 : 112, fontWeight: 800, lineHeight: 1, textTransform: 'uppercase', marginTop: 18, color: '#fff' }}>{titulo}</div>
            {subtitulo && <div style={{ display: 'flex', fontSize: 34, lineHeight: 1.3, marginTop: 22, opacity: 0.85 }}>{subtitulo}</div>}
            <div style={{ display: 'flex', width: 120, height: 8, background: VERMELHO, marginTop: 36, borderRadius: 4 }} />
          </div>
        </div>
        <div style={{ display: 'flex', height: 14, background: VERMELHO }} />
      </div>
    ),
    {
      ...ogTamanho,
      fonts: [
        { name: 'Barlow', data: f600, weight: 600, style: 'normal' },
        { name: 'Barlow', data: f800, weight: 800, style: 'normal' },
      ],
    },
  )
}
