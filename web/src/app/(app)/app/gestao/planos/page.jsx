'use client'

import { useEffect, useState } from 'react'
import { Plus } from 'lucide-react'
import { nivelDaCategoria } from '@/lib/exercicios'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela, { SeletorCategoria } from '@/components/Gestao/GestaoTela'
import { planosDe, salvarPlano, excluirPlano, hojeISO } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'
import Editor from '@/components/EditorPlano/EditorPlano'
import { avisarEvento } from '@/lib/notificacoes'

const dataBonita = (iso) => (iso ? new Date(`${iso}T12:00`).toLocaleDateString('pt-BR', { weekday: 'short', day: 'numeric', month: 'short' }) : '')
const minutos = (bs) => bs.reduce((s, b) => s + (Number(b.minutos) || 0), 0)

export default function PlanosPage() {
  const g = useGestao('tecnico')
  const [planos, setPlanos] = useState(null)
  const [editando, setEditando] = useState(null)
  const [versao, setVersao] = useState(0)
  useEffect(() => { if (g.cat) { setPlanos(null); planosDe(g.cat).then(setPlanos).catch(() => setPlanos([])) } }, [g.cat, versao])

  const hoje = hojeISO()
  const proximos = (planos || []).filter((p) => p.data >= hoje).sort((a, b) => a.data.localeCompare(b.data))
  const passados = (planos || []).filter((p) => p.data < hoje)
  const Cartao = ({ p }) => (
    <button type="button" className={styles.card} style={{ textAlign: 'left', cursor: 'pointer' }} onClick={() => setEditando(p)}>
      <span className={styles.cardTop} style={{ color: 'var(--color-accent)', fontSize: 'var(--font-size-sm)' }}>{dataBonita(p.data)}{p.hora ? ` · ${p.hora}` : ''}<span className={styles.tag}>{minutos(p.blocos)} min</span></span>
      <strong>{p.titulo || 'Treino'}</strong>
      {p.objetivo && <span className={styles.cardMeta}>{p.objetivo}</span>}
      <span className={styles.cardMeta}>{p.blocos.map((b) => `${b.nome} ${b.minutos}'`).join(' → ')}</span>
    </button>
  )

  return (
    <GestaoTela titulo="Planejar treino" g={g} precisaCategoria
      rodape={<button type="button" className={styles.primary} style={{ flex: 1 }} disabled={!g.cat} onClick={() => setEditando({ id: '', categoryId: g.cat, data: hoje, titulo: '', objetivo: '', blocos: [] })}><Plus size={16} /> Novo plano</button>}>
      <SeletorCategoria g={g} />
      {planos === null ? <p className={styles.empty}>Carregando...</p> : (
        <>
          {planos.length === 0 && <p className={styles.empty}>Nenhum plano ainda. Toque em Novo plano e marque os exercícios de cada etapa.</p>}
          {proximos.length > 0 && <span className={styles.label}>Próximos</span>}
          {proximos.map((p) => <Cartao key={p.id} p={p} />)}
          {passados.length > 0 && <span className={styles.label}>Anteriores</span>}
          {passados.map((p) => <Cartao key={p.id} p={p} />)}
        </>
      )}
      {editando && (
        <Editor key={editando.id + editando.data} p={editando} nivel={nivelDaCategoria(editando.categoryId)} horario={g.todas.find((c) => c.id === editando.categoryId)?.horario} onFechar={() => setEditando(null)}
          onSalvar={async (n) => { try { avisarEvento('treino', await salvarPlano(n, g.user.uid)); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível salvar.') } }}
          onExcluir={async () => {
            if (!confirm(`Excluir o plano de ${dataBonita(editando.data)}? Ele será apagado de vez.`)) return
            try { await excluirPlano(editando.id); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível excluir.') }
          }}
          onDuplicar={() => setEditando({ ...editando, id: '', data: hoje })} />
      )}
    </GestaoTela>
  )
}

