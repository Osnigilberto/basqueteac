'use client'

import { useEffect, useState } from 'react'
import { Plus, Trash2, X } from 'lucide-react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela, { SeletorCategoria } from '@/components/Gestao/GestaoTela'
import { planosDe, salvarPlano, excluirPlano, hojeISO } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'

const MODELO = [
  { nome: 'Aquecimento', minutos: 10, descricao: 'Corrida leve, mobilidade e drible em deslocamento' },
  { nome: 'Fundamentos', minutos: 25, descricao: '' },
  { nome: 'Jogo coletivo', minutos: 25, descricao: '' },
  { nome: 'Volta à calma', minutos: 5, descricao: 'Alongamento e conversa final' },
]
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
      <span className={styles.cardTop} style={{ color: 'var(--color-accent)', fontSize: 'var(--font-size-sm)' }}>{dataBonita(p.data)}<span className={styles.tag}>{minutos(p.blocos)} min</span></span>
      <strong>{p.titulo || 'Treino'}</strong>
      {p.objetivo && <span className={styles.cardMeta}>{p.objetivo}</span>}
      <span className={styles.cardMeta}>{p.blocos.map((b) => `${b.nome} ${b.minutos}'`).join(' → ')}</span>
    </button>
  )

  return (
    <GestaoTela titulo="Planejar treino" g={g} precisaCategoria
      rodape={<button type="button" className={styles.primary} style={{ flex: 1 }} disabled={!g.cat} onClick={() => setEditando({ id: '', categoryId: g.cat, data: hoje, titulo: '', objetivo: '', blocos: MODELO })}><Plus size={16} /> Novo plano</button>}>
      <SeletorCategoria g={g} />
      {planos === null ? <p className={styles.empty}>Carregando...</p> : (
        <>
          {planos.length === 0 && <p className={styles.empty}>Nenhum plano ainda. Comece pelo modelo: aquecimento, fundamentos, jogo e volta à calma.</p>}
          {proximos.length > 0 && <span className={styles.label}>Próximos</span>}
          {proximos.map((p) => <Cartao key={p.id} p={p} />)}
          {passados.length > 0 && <span className={styles.label}>Anteriores</span>}
          {passados.map((p) => <Cartao key={p.id} p={p} />)}
        </>
      )}
      {editando && (
        <Editor key={editando.id + editando.data} p={editando} onFechar={() => setEditando(null)}
          onSalvar={async (n) => { try { await salvarPlano(n, g.user.uid); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível salvar.') } }}
          onExcluir={async () => {
            if (!confirm(`Excluir o plano de ${dataBonita(editando.data)}? Ele será apagado de vez.`)) return
            try { await excluirPlano(editando.id); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível excluir.') }
          }}
          onDuplicar={() => setEditando({ ...editando, id: '', data: hoje })} />
      )}
    </GestaoTela>
  )
}

function Editor({ p, onFechar, onSalvar, onExcluir, onDuplicar }) {
  const [data, setData] = useState(p.data)
  const [titulo, setTitulo] = useState(p.titulo)
  const [objetivo, setObjetivo] = useState(p.objetivo)
  const [blocos, setBlocos] = useState(p.blocos)
  const muda = (i, campo, v) => setBlocos((l) => l.map((b, j) => (j === i ? { ...b, [campo]: v } : b)))
  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{p.id ? 'Editar plano' : 'Novo plano'} · {minutos(blocos)} min</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <input className={styles.input} type="date" value={data} onChange={(e) => setData(e.target.value)} />
        <input className={styles.input} placeholder="Título (ex.: Arremesso após drible)" value={titulo} onChange={(e) => setTitulo(e.target.value)} />
        <textarea className={styles.input} rows={2} placeholder="Objetivo: o que a turma deve sair sabendo" value={objetivo} onChange={(e) => setObjetivo(e.target.value)} />
        <span className={styles.label}>Blocos</span>
        {blocos.map((b, i) => (
          <div key={i} className={styles.equipe}>
            <div className={styles.equipeTop}>
              <input className={styles.input} placeholder={`Bloco ${i + 1}`} value={b.nome} onChange={(e) => muda(i, 'nome', e.target.value)} />
              <input className={styles.input} style={{ width: 76 }} inputMode="numeric" placeholder="min" value={b.minutos || ''} onChange={(e) => muda(i, 'minutos', parseInt(e.target.value.replace(/\D/g, '').slice(0, 3), 10) || 0)} />
              <button type="button" className={styles.back} aria-label="Remover bloco" onClick={() => setBlocos((l) => l.filter((_, j) => j !== i))}><Trash2 size={16} /></button>
            </div>
            <textarea className={styles.input} rows={2} placeholder="Exercícios" value={b.descricao} onChange={(e) => muda(i, 'descricao', e.target.value)} />
          </div>
        ))}
        <button type="button" className={styles.secondary} onClick={() => setBlocos((l) => [...l, { nome: '', minutos: 10, descricao: '' }])}><Plus size={16} /> Adicionar bloco</button>
        <button type="button" className={styles.primary} disabled={!blocos.some((b) => b.nome.trim())} onClick={() => onSalvar({ ...p, data, titulo, objetivo, blocos })}>Salvar plano</button>
        {p.id && (
          <div className={styles.row} style={{ justifyContent: 'space-between' }}>
            <button type="button" className={styles.secondary} onClick={onDuplicar}>Usar como modelo</button>
            <button type="button" className={styles.danger} onClick={onExcluir}>Excluir</button>
          </div>
        )}
      </div>
    </div>
  )
}
