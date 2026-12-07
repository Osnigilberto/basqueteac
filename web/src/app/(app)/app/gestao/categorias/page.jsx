'use client'

import { useState } from 'react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela from '@/components/Gestao/GestaoTela'
import { salvarCategoria } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'

export default function CategoriasPage() {
  const g = useGestao('admin')
  const [aberta, setAberta] = useState(null)
  const [aviso, setAviso] = useState('')
  const [locais, setLocais] = useState({}) // alterações já salvas

  const lista = (g.todas || []).map((c) => ({ ...c, ...locais[c.id] })).sort((a, b) => (b.active - a.active) || (a.order ?? 0) - (b.order ?? 0))

  async function salvar(c, msg) {
    try {
      await salvarCategoria(c)
      setLocais((l) => ({ ...l, [c.id]: { active: c.active, dias: c.dias, horario: c.horario, local: c.local, foco: c.foco } }))
      setAviso(msg)
    } catch {
      setAviso('Não foi possível salvar. Confira a conexão.')
    }
  }

  return (
    <GestaoTela titulo="Categorias" g={g}>
      <p className={styles.dica}>
        {lista.filter((c) => c.active).length} de {lista.length} categorias abertas. As abertas aparecem no site (Turmas e pré-inscrição) e no app.
      </p>
      {aviso && <p className={styles.dica}><strong>{aviso}</strong></p>}
      {lista.map((c) => (
        <Cartao key={c.id} c={c} aberta={aberta === c.id} onToggle={() => setAberta(aberta === c.id ? null : c.id)}
          onAtivar={(v) => salvar({ ...c, active: v }, v ? `${c.name} aberta` : `${c.name} fechada`)}
          onSalvar={(n) => { salvar(n, 'Categoria salva'); setAberta(null) }} />
      ))}
    </GestaoTela>
  )
}

function Cartao({ c, aberta, onToggle, onAtivar, onSalvar }) {
  const limpa = (v) => (v === 'A definir' ? '' : v || '')
  const [dias, setDias] = useState(limpa(c.dias))
  const [horario, setHorario] = useState(c.horario || '')
  const [local, setLocal] = useState(limpa(c.local))
  const [foco, setFoco] = useState(c.foco || '')
  return (
    <div className={styles.section}>
      <div className={styles.contador}>
        <button type="button" onClick={onToggle} style={{ flex: 1, textAlign: 'left', background: 'none', border: 'none', color: 'inherit', cursor: 'pointer' }}>
          <strong>{c.name}</strong>
          <small>{[c.idade, limpa(c.dias) || null, c.horario || null].filter(Boolean).join(' · ')}</small>
        </button>
        <label className={styles.cardMeta} style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          {c.active ? 'Aberta' : 'Fechada'}
          <input type="checkbox" checked={c.active} onChange={(e) => onAtivar(e.target.checked)} />
        </label>
      </div>
      {aberta && (
        <>
          <input className={styles.input} placeholder="Dias (ex.: Ter e Qui)" value={dias} onChange={(e) => setDias(e.target.value)} />
          <input className={styles.input} placeholder="Horário (ex.: 19h às 21h)" value={horario} onChange={(e) => setHorario(e.target.value)} />
          <input className={styles.input} placeholder="Local (ex.: Ginásio municipal)" value={local} onChange={(e) => setLocal(e.target.value)} />
          <textarea className={styles.input} rows={2} placeholder="Foco da turma" value={foco} onChange={(e) => setFoco(e.target.value)} />
          <button type="button" className={styles.primary} onClick={() => onSalvar({ ...c, dias, horario, local, foco })}>Salvar</button>
        </>
      )}
    </div>
  )
}
