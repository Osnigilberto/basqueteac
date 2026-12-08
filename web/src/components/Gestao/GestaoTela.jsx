'use client'

import { useRouter } from 'next/navigation'
import { ArrowLeft } from 'lucide-react'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from '@/app/(app)/app/torneios/torneios.module.css'

/** Moldura das telas da Gestão: cabeçalho, avisos de permissão e rodapé fixo. */
export default function GestaoTela({ titulo, g, precisaCategoria = false, rodape, voltar, children }) {
  const router = useRouter()
  if (g.loading || !g.user) return null
  let corpo = children
  if (g.permitido === null || g.todas === null) corpo = <p className={styles.empty}>Carregando...</p>
  else if (!g.permitido) corpo = <p className={styles.empty}>Esta tela é só para a administração e a comissão técnica.</p>
  else if (precisaCategoria && g.minhas.length === 0)
    corpo = <p className={styles.empty}>Você ainda não está ligado a nenhuma categoria. Peça à administração para incluir você como técnico de uma turma em Membros.</p>
  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => (voltar ? voltar() : router.push('/app/gestao'))} aria-label="Voltar"><ArrowLeft size={20} /></button>
        <h1 className={styles.title}>{titulo}</h1>
      </header>
      <div className={styles.content}>{corpo}</div>
      {rodape && g.permitido && <div className={styles.rodape} style={{ bottom: 64 }}>{rodape}</div>}
      <BottomNav />
    </main>
  )
}

export function SeletorCategoria({ g }) {
  return (
    <div className={styles.chips}>
      {g.minhas.map((c) => (
        <button key={c.id} type="button" className={c.id === g.cat ? styles.chipOn : styles.chip} onClick={() => g.setCat(c.id)}>{c.name}</button>
      ))}
    </div>
  )
}
