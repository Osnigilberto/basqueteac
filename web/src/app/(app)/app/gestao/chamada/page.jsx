'use client'

import { useEffect, useState } from 'react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela, { SeletorCategoria } from '@/components/Gestao/GestaoTela'
import { turma as lerTurma, lerChamada, salvarChamada, hojeISO } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'

const dataBonita = (iso) => new Date(`${iso}T12:00`).toLocaleDateString('pt-BR', { weekday: 'short', day: 'numeric', month: 'short' })

export default function ChamadaPage() {
  const g = useGestao('tecnico')
  const [dia, setDia] = useState(hojeISO())
  const [turma, setTurma] = useState(null)
  const [presentes, setPresentes] = useState([])
  const [obs, setObs] = useState('')
  const [salva, setSalva] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [aviso, setAviso] = useState('')

  useEffect(() => { if (g.cat) { setTurma(null); lerTurma([g.cat]).then(setTurma).catch(() => setTurma([])) } }, [g.cat])
  useEffect(() => {
    if (!g.cat) return
    setAviso('')
    lerChamada(g.cat, dia).then((c) => { setPresentes(c?.presentes || []); setObs(c?.observacao || ''); setSalva(!!c) }).catch(() => {})
  }, [g.cat, dia])

  const tog = (id) => setPresentes((p) => (p.includes(id) ? p.filter((x) => x !== id) : [...p, id]))
  async function salvar() {
    setSalvando(true)
    try {
      await salvarChamada(g.cat, dia, presentes, turma?.length || 0, obs, g.user.uid)
      setSalva(true)
      setAviso(`Chamada salva: ${presentes.length} presentes`)
    } catch { setAviso('Não foi possível salvar. Confira a conexão.') }
    setSalvando(false)
  }

  return (
    <GestaoTela titulo="Chamada" g={g} precisaCategoria
      rodape={<>
        <p>{aviso}</p>
        <button type="button" className={styles.primary} disabled={!g.cat || !turma || salvando} onClick={salvar}>{salva ? 'Atualizar chamada' : 'Salvar chamada'}</button>
      </>}>
      <SeletorCategoria g={g} />
      <div className={styles.row} style={{ alignItems: 'center' }}>
        <button type="button" className={dia === hojeISO() ? styles.chipOn : styles.chip} onClick={() => setDia(hojeISO())}>Hoje</button>
        <button type="button" className={dia === hojeISO(-1) ? styles.chipOn : styles.chip} onClick={() => setDia(hojeISO(-1))}>Ontem</button>
        <input className={styles.input} style={{ width: 'auto' }} type="date" value={dia} onChange={(e) => e.target.value && setDia(e.target.value)} />
      </div>
      {!turma ? <p className={styles.empty}>Carregando...</p> : (
        <section className={styles.section}>
          <div className={styles.contador}>
            <strong>{presentes.length}/{turma.length} presentes · {dataBonita(dia)}</strong>
            {salva && <span className={styles.tag}>salva</span>}
            <button type="button" className={styles.secondary} onClick={() => setPresentes(presentes.length === turma.length ? [] : turma.map((a) => a.id))}>
              {presentes.length === turma.length && turma.length ? 'Limpar' : 'Todos'}
            </button>
          </div>
          {turma.length === 0 && <p className={styles.empty}>Nenhum atleta nesta categoria. Aprove membros ou cadastre atletas em Atletas.</p>}
          <div className={styles.lista} style={{ maxHeight: 'none' }}>
            {turma.map((a) => (
              <label key={a.id} className={presentes.includes(a.id) ? styles.listaItemOn : styles.listaItem}>
                <span>{a.nome}{!a.temConta && <small style={{ marginLeft: 6, opacity: 0.6 }}>sem conta</small>}</span>
                <input type="checkbox" checked={presentes.includes(a.id)} onChange={() => tog(a.id)} />
              </label>
            ))}
          </div>
          <textarea className={styles.input} rows={2} placeholder="Observação do treino (opcional)" value={obs} onChange={(e) => setObs(e.target.value)} />
        </section>
      )}
    </GestaoTela>
  )
}
