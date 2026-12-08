'use client'

import { Fragment, useEffect, useState } from 'react'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela, { SeletorCategoria } from '@/components/Gestao/GestaoTela'
import { turma as lerTurma, chamadasDesde, recordesDe, treinosDe, hojeISO, idadeDe } from '@/lib/gestao'
import { CHALLENGES, TIER_COLORS } from '@/lib/challenges'
import { evolucaoMensal } from '@/lib/evolucao'
import EvolucaoMensal from '@/components/Evolucao/EvolucaoMensal'
import styles from '../../torneios/torneios.module.css'

export default function TurmaPage() {
  const g = useGestao('tecnico')
  const [dados, setDados] = useState(null)
  const [aberto, setAberto] = useState(null) // { id, evolucao }

  useEffect(() => {
    if (!g.cat) return
    setDados(null)
    ;(async () => {
      const t = await lerTurma([g.cat]).catch(() => [])
      const uids = t.filter((a) => a.uid).map((a) => a.uid)
      const [ch, rec, tr] = await Promise.all([
        chamadasDesde([g.cat], hojeISO(-30)).catch(() => []),
        recordesDe(uids).catch(() => ({})),
        treinosDe(uids, Date.now() - 30 * 86400000).catch(() => ({})),
      ])
      const linhas = t.map((a) => ({
        a,
        presencas: ch.filter((c) => c.presentes.includes(a.id)).length,
        estrelas: CHALLENGES.reduce((s, c) => s + (rec[a.uid]?.[c.id]?.stars || 0), 0),
        treinos: tr[a.uid] || 0,
      })).sort((x, y) => y.presencas - x.presencas || x.a.nome.localeCompare(y.a.nome, 'pt-BR'))
      setDados({ linhas, chamadas: ch })
    })()
  }, [g.cat])

  const n = dados?.chamadas.length || 0
  const media = !dados || !n || !dados.linhas.length ? null : Math.floor((dados.chamadas.reduce((s, c) => s + c.presentes.length, 0) * 100) / (n * dados.linhas.length))
  const cor = (p) => (p == null ? 'inherit' : p >= 75 ? '#34C759' : p >= 50 ? '#F59E0B' : 'var(--color-accent)')

  return (
    <GestaoTela titulo="Minha turma" g={g} precisaCategoria>
      <SeletorCategoria g={g} />
      {!dados ? <p className={styles.empty}>Carregando...</p> : (
        <>
          <section className={styles.section}>
            <span className={styles.label}>Últimos 30 dias</span>
            <div className={styles.row} style={{ justifyContent: 'space-around', textAlign: 'center' }}>
              <div><strong style={{ fontSize: 22 }}>{dados.linhas.length}</strong><br /><small>atletas</small></div>
              <div><strong style={{ fontSize: 22 }}>{n}</strong><br /><small>chamadas</small></div>
              <div><strong style={{ fontSize: 22 }}>{media != null ? `${media}%` : '--'}</strong><br /><small>presença</small></div>
              <div><strong style={{ fontSize: 22 }}>{dados.linhas.reduce((s, l) => s + l.treinos, 0)}</strong><br /><small>treinos IA</small></div>
            </div>
          </section>
          {n > 0 && (
            <div className={styles.row} style={{ flexWrap: 'nowrap', overflowX: 'auto' }}>
              {dados.chamadas.slice(0, 12).reverse().map((c) => (
                <div key={c.data} className={styles.card} style={{ padding: '6px 10px', alignItems: 'center', flexShrink: 0 }}>
                  <small>{c.data.slice(8)}/{c.data.slice(5, 7)}</small><strong>{c.presentes.length}</strong>
                </div>
              ))}
            </div>
          )}
          <section className={styles.section}>
            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 'var(--font-size-sm)', color: 'var(--color-text)' }}>
              <thead>
                <tr style={{ fontSize: 11, color: 'var(--color-text-tertiary)', textAlign: 'left' }}>
                  <th>Atleta</th><th style={{ width: 52 }}>PRES.</th><th style={{ width: 40 }}>★</th><th style={{ width: 36 }}>IA</th>
                </tr>
              </thead>
              <tbody>
                {dados.linhas.map((l) => {
                  const p = n ? Math.floor((l.presencas * 100) / n) : null
                  const i = idadeDe(l.a.birthDate)
                  return (
                    <Fragment key={l.a.id}>
                    <tr
                      style={{ borderTop: '1px solid var(--color-border)', cursor: 'pointer' }}
                      onClick={() => {
                        if (aberto?.id === l.a.id) return setAberto(null)
                        setAberto({ id: l.a.id, evolucao: null })
                        evolucaoMensal({ chave: l.a.id, uid: l.a.uid || null, cats: [g.cat] }).then((e) => setAberto((x) => (x?.id === l.a.id ? { ...x, evolucao: e } : x)))
                      }}
                    >
                      <td style={{ padding: '6px 0' }}>
                        <strong>{l.a.nome}</strong><br />
                        <small style={{ color: 'var(--color-text-secondary)' }}>{[i != null ? `${i} anos` : null, l.a.temConta ? null : 'sem conta'].filter(Boolean).join(' · ')}</small>
                      </td>
                      <td style={{ fontWeight: 700, color: cor(p) }}>{p != null ? `${p}%` : '--'}</td>
                      <td style={{ fontWeight: 700, color: TIER_COLORS[2] }}>{l.a.temConta ? l.estrelas : '–'}</td>
                      <td>{l.a.temConta ? l.treinos : '–'}</td>
                    </tr>
                    {aberto?.id === l.a.id && (
                      <tr>
                        <td colSpan={4} style={{ padding: '4px 0 12px' }}>
                          {aberto.evolucao ? <EvolucaoMensal dados={aberto.evolucao} semConta={!l.a.temConta} /> : <small>Carregando evolução...</small>}
                        </td>
                      </tr>
                    )}
                    </Fragment>
                  )
                })}
              </tbody>
            </table>
            {dados.linhas.length === 0 && <p className={styles.empty}>Nenhum atleta nesta categoria ainda.</p>}
          </section>
          <p className={styles.dica}>Presença conta as chamadas dos últimos 30 dias. Toque no atleta para ver a evolução mês a mês. ★ = estrelas nos desafios; IA = treinos com câmera no período.</p>
        </>
      )}
    </GestaoTela>
  )
}
