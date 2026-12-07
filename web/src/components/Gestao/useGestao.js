'use client'

import { useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import { useAuth } from '@/hooks/useAuth'
import { meuCadastro, todasCategorias, minhasCategorias } from '@/lib/gestao'

/**
 * Dados comuns das telas da Gestão. `precisa`: 'admin' ou 'tecnico'.
 * permitido: null (carregando) | true | false.
 */
export function useGestao(precisa = 'tecnico') {
  const router = useRouter()
  const { user, loading } = useAuth()
  const [eu, setEu] = useState(undefined)
  const [todas, setTodas] = useState(null)
  const [cat, setCat] = useState(null)

  useEffect(() => { if (!loading && !user) router.push('/app') }, [loading, user, router])
  useEffect(() => {
    if (!user) return
    meuCadastro(user.uid).then(setEu)
    todasCategorias().then(setTodas).catch(() => setTodas([]))
  }, [user])

  const admin = !!eu?.roles.includes('admin')
  const tecnico = admin || !!eu?.roles.includes('tecnico')
  const permitido = eu === undefined ? null : precisa === 'admin' ? admin : tecnico
  const minhas = todas ? minhasCategorias(eu, todas) : []
  useEffect(() => { if (!cat && minhas.length) setCat(minhas[0].id) }, [cat, minhas])

  const nomeCat = (id) => todas?.find((c) => c.id === id)?.name || id
  return { user, loading, eu, admin, permitido, todas, minhas, cat, setCat, nomeCat }
}
