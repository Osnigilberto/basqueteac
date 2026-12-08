'use client'

// Aba Treinos → "Do time": os planos da comissão (próximos e os 10 anteriores).
// Técnico/admin veem todas as turmas ativas e têm o atalho para o Planejar treino.
// Espelho de TreinosDoTime em android/.../ui/ProximoTreino.kt.

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { Plus } from 'lucide-react'
import { planosDasTurmas } from '@/lib/responsavel'
import { hojeISO } from '@/lib/gestao'
import { CartaoProximoTreino } from './ProximoTreino'
import styles from './ProximoTreino.module.css'

export default function TreinosDoTime({ gestor, minhas, todas }) {
  const [planos, setPlanos] = useState(null)
  const ids = gestor ? [...new Set([...todas.filter((c) => c.active).map((c) => c.id), ...minhas])] : minhas
  const chave = ids.join(',')

  useEffect(() => {
    let vivo = true
    planosDasTurmas(chave ? chave.split(',') : [])
      .catch(() => [])
      .then((l) => vivo && setPlanos(l))
    return () => {
      vivo = false
    }
  }, [chave])

  const turma = (id) => {
    const c = todas.find((x) => x.id === id) || {}
    return { nome: c.name || '', horario: c.horario || '', local: c.local || '' }
  }
  const hoje = hojeISO()
  const proximos = (planos || []).filter((p) => p.date >= hoje).sort((a, b) => a.date.localeCompare(b.date))
  const passados = (planos || []).filter((p) => p.date < hoje).sort((a, b) => b.date.localeCompare(a.date)).slice(0, 10)

  return (
    <div className={styles.lista}>
      {gestor && (
        <Link href="/app/gestao/planos" className={styles.planejar}>
          <Plus size={16} /> Planejar treino
        </Link>
      )}
      {planos === null ? (
        <p className={styles.vazio}>Carregando...</p>
      ) : planos.length === 0 ? (
        <p className={styles.vazio}>
          {gestor ? 'Nenhum treino planejado ainda. Toque em Planejar treino para montar o primeiro.' : 'A comissão ainda não planejou treinos para a sua turma.'}
        </p>
      ) : null}
      {proximos.length > 0 && <h2 className={styles.grupo}>Próximos</h2>}
      {proximos.map((p, i) => (
        <CartaoProximoTreino key={p.id} plano={p} turma={turma(p.categoryId)} titulo={i === 0 ? 'Próximo treino' : 'Treino'} abertoAntes={i === 0} />
      ))}
      {passados.length > 0 && <h2 className={styles.grupo}>Anteriores</h2>}
      {passados.map((p) => (
        <CartaoProximoTreino key={p.id} plano={p} turma={turma(p.categoryId)} titulo="Treino anterior" />
      ))}
    </div>
  )
}
