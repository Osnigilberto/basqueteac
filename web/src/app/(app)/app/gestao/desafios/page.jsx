'use client'

import { useEffect, useState } from 'react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela, { SeletorCategoria } from '@/components/Gestao/GestaoTela'
import { turma as lerTurma, recordesDe } from '@/lib/gestao'
import { CHALLENGES, CHALLENGE_CATEGORIES, TOTAL_STARS, challengesOf, TIER_COLORS } from '@/lib/challenges'
import { avisarDesafio } from '@/lib/notificacoes'
import styles from '../../torneios/torneios.module.css'

export default function DesafiosTurmaPage() {
  const g = useGestao('tecnico')
  const [fund, setFund] = useState(null)
  const [dados, setDados] = useState(null)
  const [desafio, setDesafio] = useState('')
  const [aviso, setAviso] = useState('')

  useEffect(() => {
    if (!g.cat) return
    setDados(null)
    lerTurma([g.cat]).then(async (t) => {
      const comConta = t.filter((a) => a.temConta)
      const rec = await recordesDe(comConta.map((a) => a.uid)).catch(() => ({}))
      setDados({ turma: comConta, rec })
    }).catch(() => setDados({ turma: [], rec: {} }))
  }, [g.cat])

  const lista = fund ? challengesOf(fund) : CHALLENGES
  const max = lista.length * 3
  const estrelas = (uid) => lista.reduce((s, c) => s + (dados?.rec[uid]?.[c.id]?.stars || 0), 0)
  const ranking = (dados?.turma || []).map((a) => ({ a, e: estrelas(a.uid) })).sort((x, y) => y.e - x.e)
  const ativos = ranking.filter((r) => r.e > 0).length
  const ouro = TIER_COLORS[2]

  return (
    <GestaoTela titulo="Desafios da turma" g={g} precisaCategoria>
      <SeletorCategoria g={g} />
      <div className={styles.chips}>
        <button type="button" className={!fund ? styles.chipOn : styles.chip} onClick={() => setFund(null)}>Geral</button>
        {CHALLENGE_CATEGORIES.map((f) => <button key={f.id} type="button" className={fund === f.id ? styles.chipOn : styles.chip} onClick={() => setFund(f.id)}>{f.title}</button>)}
      </div>
      {!dados ? <p className={styles.empty}>Carregando...</p> : (
        <>
          <section className={styles.section}>
            <div className={styles.row} style={{ justifyContent: 'space-around', textAlign: 'center' }}>
              <div><strong style={{ fontSize: 22 }}>{dados.turma.length}</strong><br /><small>atletas</small></div>
              <div><strong style={{ fontSize: 22 }}>{ativos}</strong><br /><small>já jogaram</small></div>
              <div><strong style={{ fontSize: 22 }}>{dados.turma.length ? (ranking.reduce((s, r) => s + r.e, 0) / dados.turma.length).toLocaleString('pt-BR', { maximumFractionDigits: 1 }) : '--'}</strong><br /><small>★ média</small></div>
            </div>
          </section>
          {dados.turma.length === 0 && <p className={styles.empty}>Os desafios são feitos no app. Atletas sem conta não aparecem aqui.</p>}
          {ranking.map(({ a, e }) => (
            <div key={a.id} className={styles.contador} style={{ padding: '6px 0' }}>
              <span style={{ width: 24, fontWeight: 700, opacity: 0.6 }}>{e > 0 ? ranking.findIndex((r) => r.e === e) + 1 : '–'}</span>
              <div style={{ flex: 1 }}>
                {a.nome}
                <div style={{ height: 5, borderRadius: 3, background: 'var(--color-border)', marginTop: 4 }}>
                  <div style={{ width: `${(e / max) * 100}%`, height: '100%', borderRadius: 3, background: ouro }} />
                </div>
              </div>
              <strong style={{ color: ouro, minWidth: 48, textAlign: 'right' }}>★ {e}</strong>
            </div>
          ))}
          <p className={styles.dica}>Total possível: {fund ? max : TOTAL_STARS} estrelas.</p>
          <section className={styles.section}>
            <strong>Avisar a turma</strong>
            <p className={styles.dica}>Manda o aviso “Novo desafio da turma” para os atletas e responsáveis da turma (quem ativou os avisos).</p>
            <select className={styles.input} value={desafio} onChange={(e) => { setDesafio(e.target.value); setAviso('') }}>
              <option value="">Escolha o desafio</option>
              {lista.map((c) => <option key={c.id} value={c.title}>{c.title}</option>)}
            </select>
            <button
              type="button"
              className={styles.primary}
              style={{ marginTop: 8 }}
              disabled={!desafio || aviso === '...'}
              onClick={async () => {
                setAviso('...')
                try {
                  const n = await avisarDesafio(g.cat, desafio)
                  setAviso(n ? `Aviso enviado para ${n} aparelho${n > 1 ? 's' : ''}.` : 'Ninguém da turma ativou os avisos ainda.')
                } catch (e) {
                  setAviso(e.message || 'Não foi possível enviar.')
                }
              }}
            >
              Enviar aviso
            </button>
            {aviso && aviso !== '...' && <p className={styles.dica}>{aviso}</p>}
          </section>
        </>
      )}
    </GestaoTela>
  )
}
