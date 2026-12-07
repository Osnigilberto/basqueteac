'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { ArrowLeft, Plus, Trophy } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { listarTorneios, ehGestor } from '@/lib/torneioRepo'
import { formato } from '@/lib/torneio'
import { modalidade } from '@/lib/modalidade'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from './torneios.module.css'

export default function TorneiosPage() {
  const router = useRouter()
  const { user, loading } = useAuth()
  const [lista, setLista] = useState(null)
  const [erro, setErro] = useState(false)
  const [gestor, setGestor] = useState(false)

  useEffect(() => {
    if (!loading && !user) router.push('/app')
  }, [loading, user, router])

  useEffect(() => {
    if (!user) return
    ehGestor(user.uid).then(setGestor)
    listarTorneios()
      .then(setLista)
      .catch((e) => {
        console.error('[torneios]', e)
        setErro(true)
        setLista([])
      })
  }, [user])

  if (loading || !user) return null

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.push('/app/game')} aria-label="Voltar">
          <ArrowLeft size={20} />
        </button>
        <h1 className={styles.title}>Torneios</h1>
        {gestor && (
          <Link href="/app/torneios/novo" className={styles.primary}>
            <Plus size={16} /> Criar
          </Link>
        )}
      </header>

      <div className={styles.content}>
        {lista === null && <p className={styles.empty}>Carregando...</p>}
        {erro && <p className={styles.empty}>Não foi possível carregar os torneios.</p>}
        {lista?.length === 0 && !erro && (
          <p className={styles.empty}>
            Nenhum torneio ainda.{gestor ? ' Toque em Criar para montar o primeiro.' : ''}
          </p>
        )}
        {lista?.map((t) => (
          <Link key={t.id} href={`/app/torneios/${t.id}`} className={styles.card}>
            <span className={styles.cardTop}>
              <Trophy size={16} /> {t.nome}
              <span className={t.encerrado ? styles.tag : styles.tagLive}>{t.encerrado ? 'Encerrado' : 'Em andamento'}</span>
            </span>
            <span className={styles.cardMeta}>
              {modalidade(t.modalidade)?.titulo || t.modalidade} · {formato(t.formato).titulo} · {t.equipes.length} equipes
              {t.data ? ` · ${new Date(t.data).toLocaleDateString('pt-BR')}` : ''}
              {t.local ? ` · ${t.local}` : ''}
            </span>
          </Link>
        ))}
      </div>
      <BottomNav />
    </main>
  )
}
