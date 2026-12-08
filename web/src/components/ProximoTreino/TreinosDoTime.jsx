'use client'

// Aba Treinos → "Do time": os planos da comissão (próximos e os 10 anteriores).
// Técnico/admin veem todas as turmas ativas, editam e iniciam o treino pelo cartão.
// Espelho de TreinosDoTime em android/.../ui/ProximoTreino.kt.

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { Plus } from 'lucide-react'
import { planosDasTurmas } from '@/lib/responsavel'
import { hojeISO, chamadasDesde, salvarPlano, excluirPlano } from '@/lib/gestao'
import { nivelDaCategoria } from '@/lib/exercicios'
import Editor from '@/components/EditorPlano/EditorPlano'
import { avisarEvento } from '@/lib/notificacoes'
import { CartaoTreino } from './ProximoTreino'
import styles from './ProximoTreino.module.css'

const dataBonita = (iso) => (iso ? new Date(`${iso}T12:00`).toLocaleDateString('pt-BR', { weekday: 'short', day: 'numeric', month: 'short' }) : '')

export default function TreinosDoTime({ uid, gestor, minhas, todas, onTreinarIA }) {
  const [dados, setDados] = useState(null)
  const [versao, setVersao] = useState(0)
  const [editando, setEditando] = useState(null)
  const ids = gestor ? [...new Set([...todas.filter((c) => c.active).map((c) => c.id), ...minhas])] : minhas
  const chave = ids.join(',')

  useEffect(() => {
    let vivo = true
    const cats = chave ? chave.split(',') : []
    planosDasTurmas(cats)
      .catch(() => [])
      .then(async (planos) => {
        const desde = planos.reduce((m, p) => (p.date < m ? p.date : m), hojeISO())
        const chamadas = await chamadasDesde(cats, desde).catch(() => [])
        const porDia = Object.fromEntries(chamadas.map((c) => [`${c.categoryId}_${c.data}`, c]))
        if (vivo) setDados({ planos, porDia })
      })
    return () => {
      vivo = false
    }
  }, [chave, versao])

  const turma = (id) => {
    const c = todas.find((x) => x.id === id) || {}
    return { nome: c.name || '', horario: c.horario || '', local: c.local || '' }
  }
  const planos = dados?.planos
  const hoje = hojeISO()
  const proximos = (planos || []).filter((p) => p.date >= hoje).sort((a, b) => a.date.localeCompare(b.date))
  const passados = (planos || []).filter((p) => p.date < hoje).sort((a, b) => b.date.localeCompare(a.date)).slice(0, 10)
  const editar = (p) => setEditando({ id: p.id, categoryId: p.categoryId, data: p.date, hora: p.hora || '', titulo: p.titulo || '', objetivo: p.objetivo || '', blocos: p.blocos || [] })
  const cartao = (p, aberto = false) => (
    <CartaoTreino
      key={p.id}
      plano={p}
      turma={turma(p.categoryId)}
      uid={uid}
      abertoAntes={aberto}
      gestor={gestor}
      chamada={dados.porDia[`${p.categoryId}_${p.date}`] || null}
      onEditar={() => editar(p)}
      onTreinarIA={onTreinarIA}
    />
  )

  return (
    <div className={styles.lista}>
      {!planos ? (
        <p className={styles.vazio}>Carregando...</p>
      ) : planos.length === 0 ? (
        <p className={styles.vazio}>
          {gestor ? 'Nenhum treino planejado ainda. Toque em Planejar treino para montar o primeiro.' : 'A comissão ainda não planejou treinos para a sua turma.'}
        </p>
      ) : null}
      {proximos.length > 0 && <h2 className={styles.grupo}>Próximos</h2>}
      {planos && proximos.map((p, i) => cartao(p, i === 0))}
      {passados.length > 0 && <h2 className={styles.grupo}>Anteriores</h2>}
      {planos && passados.map((p) => cartao(p))}
      {gestor && (
        <Link href="/app/gestao/planos" className={styles.planejar}>
          <Plus size={16} /> Planejar treino
        </Link>
      )}

      {editando && (
        <Editor
          key={editando.id + editando.data}
          p={editando}
          nivel={nivelDaCategoria(editando.categoryId)}
          horario={turma(editando.categoryId).horario}
          onFechar={() => setEditando(null)}
          onSalvar={async (n) => {
            try {
              const id = await salvarPlano(n, uid)
              avisarEvento('treino', id)
              setEditando(null)
              setVersao((v) => v + 1)
            } catch {
              alert('Não foi possível salvar.')
            }
          }}
          onExcluir={async () => {
            if (!confirm(`Excluir o plano de ${dataBonita(editando.data)}? Ele será apagado de vez.`)) return
            try {
              await excluirPlano(editando.id)
              setEditando(null)
              setVersao((v) => v + 1)
            } catch {
              alert('Não foi possível excluir.')
            }
          }}
          onDuplicar={() => setEditando({ ...editando, id: '', data: hoje })}
        />
      )}
    </div>
  )
}
