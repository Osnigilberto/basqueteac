'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { ArrowLeft, UserCog, Shapes, Link2, IdCard, ListChecks, Dumbbell, Trophy, Users } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { meuCadastro, rotuloFuncoes, listarMembros } from '@/lib/gestao'
import BottomNav from '@/components/BottomNav/BottomNav'
import styles from '../torneios/torneios.module.css'

const ADM = [
  { icone: UserCog, titulo: 'Membros', texto: 'Aprovar cadastros, funções e categorias', href: '/app/gestao/membros' },
  { icone: Shapes, titulo: 'Categorias', href: '/app/gestao/categorias', texto: 'Abrir turmas, dias, horário e local' },
  { icone: Link2, titulo: 'Convites', href: '/app/gestao/convites', texto: 'Código para entrar numa categoria' },
  { icone: IdCard, titulo: 'Atletas', href: '/app/gestao/atletas', texto: 'Cadastro por categoria' },
]
const COM = [
  { icone: ListChecks, titulo: 'Chamada', href: '/app/gestao/chamada', texto: 'Presença dos treinos' },
  { icone: Dumbbell, titulo: 'Planejar treino', href: '/app/gestao/planos', texto: 'Treino da categoria' },
  { icone: Trophy, titulo: 'Desafios', href: '/app/gestao/desafios', texto: 'Ranking de estrelas da turma' },
  { icone: Users, titulo: 'Minha turma', href: '/app/gestao/turma', texto: 'Presença, estrelas e treinos' },
]

function Tile({ f, aviso }) {
  const corpo = (
    <>
      <span className={styles.cardTop}>
        <f.icone size={18} /> {f.titulo}
        {aviso > 0 && <span className={styles.tagLive}>{aviso}</span>}
        {!f.href && <span className={styles.tag}>em breve no site</span>}
      </span>
      <span className={styles.cardMeta}>{f.texto}</span>
    </>
  )
  return f.href ? <Link href={f.href} className={styles.card}>{corpo}</Link> : <div className={styles.card} style={{ opacity: 0.6 }}>{corpo}</div>
}

export default function GestaoPage() {
  const router = useRouter()
  const { user, loading } = useAuth()
  const [eu, setEu] = useState(undefined)
  const [pendentes, setPendentes] = useState(0)

  useEffect(() => { if (!loading && !user) router.push('/app') }, [loading, user, router])
  useEffect(() => {
    if (!user) return
    meuCadastro(user.uid).then((m) => {
      setEu(m)
      if (m?.roles.includes('admin')) listarMembros().then((l) => setPendentes(l.filter((x) => x.status === 'pendente').length)).catch(() => {})
    })
  }, [user])

  if (loading || !user) return null
  const admin = eu?.roles.includes('admin')
  const tecnico = admin || eu?.roles.includes('tecnico')

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.push('/app/profile')} aria-label="Voltar"><ArrowLeft size={20} /></button>
        <h1 className={styles.title}>Gestão</h1>
      </header>
      <div className={styles.content}>
        {eu === undefined && <p className={styles.empty}>Carregando...</p>}
        {eu && <p className={styles.cardMeta}>{rotuloFuncoes(eu.roles)}</p>}
        {eu !== undefined && !tecnico && <p className={styles.empty}>A Gestão é só para administração e comissão técnica.</p>}
        {admin && <><span className={styles.label}>Administração</span>{ADM.map((f) => <Tile key={f.titulo} f={f} aviso={f.titulo === 'Membros' ? pendentes : 0} />)}</>}
        {tecnico && <><span className={styles.label}>Comissão técnica</span>{COM.map((f) => <Tile key={f.titulo} f={f} />)}</>}
      </div>
      <BottomNav />
    </main>
  )
}
