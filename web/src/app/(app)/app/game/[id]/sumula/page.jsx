'use client'

// Súmula do jogo para imprimir ou salvar em PDF (A4), igual à do app:
// cabeçalho, placar, estatísticas por equipe com totais, faltas, pedidos de
// tempo e assinaturas. Funciona para qualquer jogo, inclusive encerrados.

import { useEffect, useState } from 'react'
import { useParams, useRouter } from 'next/navigation'
import { collection, doc, getDoc, getDocs } from 'firebase/firestore'
import { ArrowLeft, Printer } from 'lucide-react'
import { db } from '@/lib/firebase'
import { displayName } from '@/lib/format'
import { gameMvp } from '@/lib/gameStats'
import { modalidade, regrasDoJogo, nomePeriodo } from '@/lib/modalidade'
import styles from './page.module.css'

const COLUNAS = [
  ['points', 'PTS'],
  ['threePointers', '3PT'],
  ['rebounds', 'REB'],
  ['assists', 'AST'],
  ['steals', 'ROU'],
  ['blocks', 'TOC'],
  ['fouls', 'FAL'],
]

function dataLonga(ts) {
  const d = ts?.toDate?.() ?? new Date()
  const s = d.toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
  const h = d.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' }).replace(':', 'h')
  return `${s.charAt(0).toUpperCase()}${s.slice(1)} · ${h}`
}

export default function Sumula() {
  const { id } = useParams()
  const router = useRouter()
  const [jogo, setJogo] = useState(null)
  const [linhas, setLinhas] = useState([])
  const [perfis, setPerfis] = useState({})
  const [erro, setErro] = useState(false)

  useEffect(() => {
    if (!id) return
    async function carregar() {
      try {
        const [g, st] = await Promise.all([getDoc(doc(db, 'games', id)), getDocs(collection(db, 'games', id, 'stats'))])
        if (!g.exists()) return setErro(true)
        const ls = st.docs.map((d) => ({ uid: d.id, ...d.data() }))
        const ps = await Promise.all(ls.map(async (l) => [l.uid, (await getDoc(doc(db, 'users', l.uid))).data() || {}]))
        setJogo({ id: g.id, ...g.data() })
        setLinhas(ls)
        setPerfis(Object.fromEntries(ps))
      } catch (e) {
        console.error('[sumula]', e)
        setErro(true)
      }
    }
    carregar()
  }, [id])

  if (erro) return <main className={styles.vazio}>Jogo não encontrado.</main>
  if (!jogo) return <main className={styles.vazio}>Carregando súmula…</main>

  const r = regrasDoJogo(jogo)
  const mod = modalidade(jogo.modalidade)
  const fim = jogo.status === 'finished'
  const venceu = fim ? (jogo.teamA.score > jogo.teamB.score ? 'A' : jogo.teamB.score > jogo.teamA.score ? 'B' : null) : null
  const mvp = gameMvp(linhas.map((l) => ({ ...l, points: l.points || 0 })))
  const nome = (uid) => perfis[uid]?.name || displayName(perfis[uid])
  const regras = [
    r.pontosVitoria && `Vence quem chegar a ${r.pontosVitoria}`,
    r.minutos && (r.periodos > 1 ? `${r.periodos} x ${r.minutos} min` : `${r.minutos} min`),
    r.posse && `Posse ${r.posse}s`,
    r.faltaBonus && `Lances livres a partir da ${r.faltaBonus}ª falta coletiva`,
    r.limiteFaltas && `${r.limiteFaltas} faltas excluem`,
  ].filter(Boolean)
  const periodo = jogo.periodo || 1

  return (
    <main className={styles.pagina}>
      <div className={styles.barra}>
        <button type="button" onClick={() => router.back()}>
          <ArrowLeft size={16} /> Voltar
        </button>
        <button type="button" className={styles.imprimir} onClick={() => window.print()}>
          <Printer size={16} /> Imprimir / salvar PDF
        </button>
      </div>

      <article className={styles.folha}>
        <header className={styles.topo}>
          <div>
            <h1>SÚMULA DE JOGO</h1>
            <p>Farmers Basquete · Associação</p>
            <b>{[mod?.titulo || 'Racha', jogo.torneio?.nome].filter(Boolean).join(' · ')}</b>
          </div>
          <div className={styles.direita}>
            <b>{fim ? 'ENCERRADO' : jogo.status === 'live' ? 'EM ANDAMENTO' : 'AGENDADO'}</b>
            <span>Nº {jogo.id.slice(0, 8).toUpperCase()}</span>
          </div>
        </header>

        <div className={styles.quando}>
          <span>{dataLonga(jogo.date)}</span>
          <span>Local: {jogo.location || '—'}</span>
        </div>

        <section className={styles.placar}>
          <div>
            <b>{jogo.teamA.name}</b>
            {venceu === 'A' && <small>VENCEDOR</small>}
          </div>
          <div className={styles.numeros}>
            <span className={venceu === 'A' ? styles.vence : ''}>{jogo.teamA.score}</span>
            <i>x</i>
            <span className={venceu === 'B' ? styles.vence : ''}>{jogo.teamB.score}</span>
            {(periodo > r.periodos || r.periodos > 1) && (
              <em>{periodo > r.periodos ? nomePeriodo(periodo, r) : `${r.periodos} períodos`}</em>
            )}
          </div>
          <div className={styles.dir}>
            <b>{jogo.teamB.name}</b>
            {venceu === 'B' && <small>VENCEDOR</small>}
          </div>
        </section>

        {regras.length > 0 && <p className={styles.regras}>Regras: {regras.join(' · ')}</p>}

        {['A', 'B'].map((t) => {
          const time = t === 'A' ? jogo.teamA : jogo.teamB
          const minhas = linhas.filter((l) => l.team === t).sort((a, b) => (b.points || 0) - (a.points || 0))
          const tot = (k) => minhas.reduce((s, l) => s + (l[k] || 0), 0)
          return (
            <section key={t} className={styles.equipe}>
              <div className={styles.titulo}>
                <b>{time.name.toUpperCase()}</b>
                <span>
                  {mod && `Faltas coletivas: ${time.fouls || 0}`}
                  {r.pedidosTempo > 0 && `   Pedidos de tempo: ${time.timeouts || 0}`}
                </span>
              </div>
              <table>
                <thead>
                  <tr>
                    <th>JOGADOR</th>
                    {COLUNAS.map(([, c]) => (
                      <th key={c}>{c}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {minhas.length === 0 && (
                    <tr>
                      <td colSpan={8}>Sem estatísticas individuais registradas.</td>
                    </tr>
                  )}
                  {minhas.map((l) => (
                    <tr key={l.uid}>
                      <td>
                        {nome(l.uid)}
                        {mvp?.uids?.includes(l.uid) && ' ★ MVP'}
                        {r.limiteFaltas && (l.fouls || 0) >= r.limiteFaltas && ' (excluído)'}
                      </td>
                      {COLUNAS.map(([k], i) => (
                        <td key={k} className={i === 0 ? styles.forte : ''}>
                          {l[k] || 0}
                        </td>
                      ))}
                    </tr>
                  ))}
                </tbody>
                <tfoot>
                  <tr>
                    <td>TOTAL</td>
                    <td>{time.score}</td>
                    {COLUNAS.slice(1).map(([k]) => (
                      <td key={k}>{tot(k)}</td>
                    ))}
                  </tr>
                </tfoot>
              </table>
            </section>
          )
        })}

        <p className={styles.legenda}>
          PTS pontos · 3PT cestas de 3 · REB rebotes · AST assistências · ROU roubos · TOC tocos · FAL faltas pessoais
        </p>

        <div className={styles.assinaturas}>
          {['Árbitro', 'Mesário / apontador', `Capitão — ${jogo.teamA.name}`, `Capitão — ${jogo.teamB.name}`].map((a) => (
            <span key={a}>{a}</span>
          ))}
        </div>

        <footer className={styles.rodape}>
          Gerado pelo site Farmers em {new Date().toLocaleString('pt-BR')} · basqueteac.vercel.app/app/game/{jogo.id}
        </footer>
      </article>
    </main>
  )
}
