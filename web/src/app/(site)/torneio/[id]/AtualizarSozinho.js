'use client'

import { useEffect } from 'react'
import { useRouter } from 'next/navigation'

/** Recarrega os dados da página (no servidor) a cada 30 segundos. */
export default function AtualizarSozinho({ segundos = 30 }) {
  const router = useRouter()
  useEffect(() => {
    const iv = setInterval(() => router.refresh(), segundos * 1000)
    return () => clearInterval(iv)
  }, [router, segundos])
  return <p style={{ marginTop: 16, fontSize: 13, color: 'var(--texto-suave)' }}>Placares atualizados automaticamente.</p>
}
