'use client'

// Faixa "Sincronizando… salvo no aparelho" enquanto houver gravações pendentes.
// Só aparece após 1,5 s, para não piscar com internet boa. Espelho de AvisoSincronizando.kt.

import { useEffect, useState } from 'react'
import { useSincronizando } from '@/lib/sincronizar'

export default function Sincronizando() {
  const pendentes = useSincronizando()
  const [mostrar, setMostrar] = useState(false)
  useEffect(() => {
    const t = setTimeout(() => setMostrar(pendentes > 0), pendentes > 0 ? 1500 : 0)
    return () => clearTimeout(t)
  }, [pendentes])
  if (!mostrar) return null
  return (
    <div
      role="status"
      style={{
        position: 'fixed', left: '50%', bottom: 'calc(88px + env(safe-area-inset-bottom))', transform: 'translateX(-50%)',
        zIndex: 1000, display: 'flex', alignItems: 'center', gap: 8, padding: '8px 16px', borderRadius: 999,
        background: '#222', color: '#fff', fontSize: 14, fontWeight: 600, boxShadow: '0 4px 14px rgba(0,0,0,.25)', whiteSpace: 'nowrap',
      }}
    >
      <span
        style={{ width: 12, height: 12, border: '2px solid #fff', borderTopColor: 'transparent', borderRadius: '50%', animation: 'girarSinc 0.8s linear infinite' }}
      />
      Sincronizando… salvo no aparelho
      <style>{'@keyframes girarSinc{to{transform:rotate(360deg)}}'}</style>
    </div>
  )
}
