'use client'

// Página do mapa para o app Android (abre numa WebView): o app passa ?lat=&lng=&endereco=
// e recebe a escolha por FarmersApp.escolher(json) (ponte JavaScript da WebView).
// No navegador comum, só mostra o mapa.

import { Suspense } from 'react'
import { useSearchParams } from 'next/navigation'
import MapaPin from '@/components/MapaPin/MapaPin'

function Escolher() {
  const p = useSearchParams()
  const lat = Number(p.get('lat'))
  const lng = Number(p.get('lng'))
  const inicial = lat && lng ? { lat, lng, endereco: p.get('endereco') || '' } : null
  const app = typeof window !== 'undefined' ? window.FarmersApp : null
  return (
    <main style={{ height: '100dvh', padding: 12, boxSizing: 'border-box', display: 'flex', background: 'var(--color-surface)' }}>
      <div style={{ flex: 1, display: 'flex' }}>
        <MapaPin
          inicial={inicial}
          onEscolher={(r) => app?.escolher(JSON.stringify(r))}
          onFechar={app ? () => app.fechar() : undefined}
        />
      </div>
    </main>
  )
}

export default function Page() {
  return <Suspense><Escolher /></Suspense>
}
