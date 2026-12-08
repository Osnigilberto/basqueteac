'use client'

// Treino do time (plano da comissão). Espelho de android/.../ui/ProximoTreino.kt:
// - CartaoHoje: Início, um cartão só com o treino do time e a sequência;
// - CartaoTreino: aba Treinos → Do time, com os exercícios em lista, Editar/Iniciar
//   para a comissão e "Treinar em casa" para o atleta nos treinos que já passaram.

import { useEffect, useMemo, useState } from 'react'
import Link from 'next/link'
import { CalendarDays, CheckCircle2, ChevronDown, ChevronRight, Flame, Home, Pencil, Play, PlayCircle, X } from 'lucide-react'
import { meuProximoTreino } from '@/lib/responsavel'
import { ETAPAS, escolhasDe, exercicio, nomeFundamento } from '@/lib/exercicios'
import { animacaoDe } from '@/lib/animacoes'
import { hojeISO } from '@/lib/gestao'
import { horaDoPlano } from '@/lib/hora'
import { drillDoFundamento, saveGuidedSession, trainingStreak, dayKey } from '@/lib/trainingStore'
import QuadraAnimada from '@/components/Quadra/QuadraAnimada'
import styles from './ProximoTreino.module.css'

const DIAS = ['domingo', 'segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado']

/** "Hoje", "Amanhã", "Ontem" ou "quinta, 11/12" */
export function quandoTreino(iso) {
  const [a, m, d] = iso.split('-').map(Number)
  const dia = new Date(a, m - 1, d)
  const hoje = new Date()
  hoje.setHours(0, 0, 0, 0)
  const dif = Math.round((dia - hoje) / 86400000)
  if (dif === 0) return 'Hoje'
  if (dif === 1) return 'Amanhã'
  if (dif === -1) return 'Ontem'
  return `${DIAS[dia.getDay()]}, ${String(d).padStart(2, '0')}/${String(m).padStart(2, '0')}`
}

/** O plano como exercícios do banco por etapa, mais o texto livre dos planos antigos. */
export function lerPlano(blocos = []) {
  const { escolhas, extras } = escolhasDe(blocos)
  let inicio = 0
  const etapas = ETAPAS.map((et) => ({ nome: et.nome, lista: (escolhas[et.id] || []).map(exercicio).filter(Boolean) }))
    .filter((e) => e.lista.length)
    .map((e) => {
      const r = { ...e, inicio }
      inicio += e.lista.length
      return r
    })
  return { etapas, extras, exercicios: etapas.flatMap((e) => e.lista) }
}

/** Título do técnico ou, sem título, os fundamentos do dia ("Arremesso e defesa"). */
export function tituloDe(plano, lido) {
  if (plano.titulo) return plano.titulo
  const f = [...new Set(lido.exercicios.filter((e) => e.bloco === 'fundamentos').map((e) => nomeFundamento(e.fundamento)))]
  if (!f.length) return 'Treino'
  if (f.length === 1) return f[0]
  return [f[0], ...f.slice(1, -1).map((x) => x.toLowerCase())].join(', ') + ` e ${f[f.length - 1].toLowerCase()}`
}

function resumo(plano, turma, lido) {
  const total = (plano.blocos || []).reduce((s, b) => s + (Number(b.minutos) || 0), 0)
  const n = lido.exercicios.length
  const nb = (plano.blocos || []).length
  return [
    turma?.local,
    total > 0 && `${total} min`,
    n > 0 ? `${n} ${n === 1 ? 'exercício' : 'exercícios'}` : `${nb} ${nb === 1 ? 'bloco' : 'blocos'}`,
  ].filter(Boolean).join(' · ')
}

/** Dá para fazer sozinho em casa: tem treino com IA do fundamento ou está marcado no catálogo ("casa"). */
export const sozinho = (e) => e.bloco !== 'jogo' && (!!drillDoFundamento(e.fundamento) || !!e.casa)

/* ------------------------------------------------------------ Início: cartão "Hoje" */

/** Início: o treino do time (hoje ou o próximo) e, embaixo, a sequência e o atalho do treino com IA. */
export function CartaoHoje({ uid, dias = [], children }) {
  const [time, setTime] = useState(null)
  useEffect(() => {
    if (!uid) return
    let vivo = true
    meuProximoTreino(uid).then((d) => vivo && setTime(d))
    return () => {
      vivo = false
    }
  }, [uid])
  const streak = trainingStreak(dias)
  const treinouHoje = dias.includes(dayKey(new Date()))
  const lido = useMemo(() => (time ? lerPlano(time.plano.blocos) : null), [time])

  return (
    <section className={styles.card}>
      <div className={styles.header}>
        <CalendarDays size={14} /> HOJE
        <span className={`${styles.streak} ${streak > 0 ? styles.streakOn : ''}`}>
          <Flame size={14} />
          {streak === 0 ? 'sem sequência' : streak === 1 ? '1 dia' : `${streak} dias`}
        </span>
      </div>

      {time && (
        <Link href="/app/training" className={styles.timeHoje}>
          <span className={styles.timeTexto}>
            <small>
              {time.plano.date === hojeISO() ? 'Treino do time' : 'Próximo treino do time'}
              {time.turma.nome && ` · ${time.turma.nome}`}
            </small>
            <span className={styles.quando}>{[quandoTreino(time.plano.date), horaDoPlano(time.plano, time.turma.horario)].filter(Boolean).join(' · ')}</span>
            <strong>{tituloDe(time.plano, lido)}</strong>
            <span className={styles.metaLinha}>{resumo(time.plano, time.turma, lido)}</span>
          </span>
          <ChevronRight size={18} />
        </Link>
      )}

      <p className={styles.sequencia}>
        <Flame size={16} className={streak > 0 ? styles.chama : undefined} />
        {treinouHoje
          ? 'Você já treinou hoje. Amanhã tem mais!'
          : streak === 0
            ? 'Treine hoje para começar uma sequência.'
            : 'Treine hoje para manter a sequência.'}
      </p>
      {children}
      <Link href="/app/training?aba=ia" className={styles.treinarIA}>
        Treinar com IA <ChevronRight size={16} />
      </Link>
    </section>
  )
}

/* ------------------------------------------------------------ o cartão do treino */

/**
 * Um treino do time. Comissão: Editar e Iniciar treino. Atleta: "Você participou" e,
 * nos que já passaram, Treinar em casa (onTreinarIA abre o treino com IA do fundamento).
 */
export function CartaoTreino({ plano, turma, uid, abertoAntes = false, gestor = false, chamada = null, onEditar, onTreinarIA }) {
  const [aberto, setAberto] = useState(abertoAntes)
  const lido = useMemo(() => lerPlano(plano.blocos), [plano.blocos])
  const hoje = hojeISO()
  const passou = plano.date < hoje
  const realizado = plano.status === 'realizado' || !!chamada
  const presentes = plano.presentes ?? chamada?.presentes.length
  const participei = !!chamada?.presentes.includes(uid)

  return (
    <section className={styles.card}>
      <button type="button" className={styles.topo} onClick={() => setAberto((v) => !v)} aria-expanded={aberto}>
        <span className={styles.header}>
          <CalendarDays size={14} /> {[quandoTreino(plano.date), horaDoPlano(plano, turma.horario)].filter(Boolean).join(' · ').toUpperCase()}
          {turma.nome && <span className={styles.turma}>{turma.nome}</span>}
        </span>
        <strong className={styles.titulo}>{tituloDe(plano, lido)}</strong>
        {plano.objetivo && <span className={styles.objetivo}>{plano.objetivo}</span>}
        <span className={styles.meta}>
          {resumo(plano, turma, lido)}
          <ChevronDown size={16} className={`${styles.seta} ${aberto ? styles.setaAberta : ''}`} />
        </span>
      </button>

      {(realizado || participei) && (
        <div className={styles.selos}>
          {realizado && <span className={styles.seloOk}>Realizado{presentes != null && ` · ${presentes} presentes`}</span>}
          {participei && <span className={styles.seloEu}>Você participou</span>}
        </div>
      )}

      {gestor && (
        <div className={styles.acoes}>
          <button type="button" className={styles.botaoContorno} onClick={onEditar}>
            <Pencil size={15} /> Editar
          </button>
          {plano.date <= hoje && (
            <Link href={`/app/gestao/treino/${plano.id}`} className={styles.botaoCheio}>
              {realizado ? <CheckCircle2 size={15} /> : <Play size={15} />} {realizado ? 'Rever chamada' : 'Iniciar treino'}
            </Link>
          )}
        </div>
      )}

      {aberto && <ListaExercicios lido={lido} uid={uid} emCasa={passou && !gestor} onTreinarIA={onTreinarIA} />}
    </section>
  )
}

/** Os exercícios numerados por etapa; tocando mostra a descrição e a dica. */
function ListaExercicios({ lido, uid, emCasa, onTreinarIA }) {
  const [vendo, setVendo] = useState(null)
  const [guiado, setGuiado] = useState(null)
  const [abertoId, setAbertoId] = useState(null)

  return (
    <div className={styles.exercicios}>
      {lido.etapas.map((et) => (
        <div key={et.nome}>
          <h4 className={styles.etapa}>
            {et.nome} · {et.lista.reduce((s, e) => s + e.minutos, 0)} min
          </h4>
          <ol className={styles.listaEx}>
            {et.lista.map((e, i) => {
              const n = et.inicio + i + 1
              const aberto = abertoId === e.id
              const drill = drillDoFundamento(e.fundamento)
              return (
                <li key={e.id} className={styles.ex}>
                  <div className={styles.exLinha}>
                    <button type="button" className={styles.exAbrir} onClick={() => setAbertoId(aberto ? null : e.id)} aria-expanded={aberto}>
                      <span className={styles.num}>{n}</span>
                      <span className={styles.exTexto}>
                        <strong>{e.nome}</strong>
                        <small>
                          {e.minutos} min · {e.material}
                        </small>
                      </span>
                    </button>
                    {animacaoDe(e.id) && (
                      <button type="button" className={styles.play} onClick={() => setVendo(e)} aria-label={`Ver ${e.nome} na quadra`}>
                        <PlayCircle size={22} />
                      </button>
                    )}
                  </div>
                  {aberto && (
                    <div className={styles.exDetalhe}>
                      <p>{e.descricao}</p>
                      {e.dica && <p className={styles.dica}>Dica: {e.dica}</p>}
                    </div>
                  )}
                  {emCasa && sozinho(e) && (
                    <button type="button" className={styles.casa} onClick={() => (drill && onTreinarIA ? onTreinarIA(drill) : setGuiado(e))}>
                      <Home size={14} /> {drill && onTreinarIA ? 'Treinar em casa com IA' : 'Treinar em casa'}
                    </button>
                  )}
                </li>
              )
            })}
          </ol>
        </div>
      ))}
      {lido.extras.length > 0 && (
        <ol className={styles.blocos}>
          {lido.extras.map((b, i) => (
            <li key={i}>
              <div className={styles.blocoTopo}>
                <strong>{b.nome || 'Bloco'}</strong>
                {b.minutos > 0 && <span>{b.minutos} min</span>}
              </div>
              {b.descricao && <p>{b.descricao}</p>}
            </li>
          ))}
        </ol>
      )}

      {vendo && <JanelaQuadra e={vendo} onFechar={() => setVendo(null)} />}
      {guiado && <TreinoGuiado e={guiado} uid={uid} onFechar={() => setGuiado(null)} />}
    </div>
  )
}

/** O exercício animado na quadra. */
export function JanelaQuadra({ e, onFechar }) {
  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} onClick={(ev) => ev.stopPropagation()} role="dialog" aria-label={e.nome}>
        <div className={styles.dialogTopo}>
          <strong>{e.nome}</strong>
          <button type="button" onClick={onFechar} aria-label="Fechar">
            <X size={18} />
          </button>
        </div>
        <QuadraAnimada animacao={animacaoDe(e.id)} />
        <small>
          {e.material} · {e.minutos} min. {e.descricao}
        </small>
      </div>
    </div>
  )
}

/** Hook do cronômetro regressivo (segundos). */
export function useCronometro(total) {
  const [resta, setResta] = useState(total)
  const [rodando, setRodando] = useState(false)
  useEffect(() => {
    if (!rodando) return
    const id = setInterval(() => {
      setResta((r) => {
        if (r <= 1) {
          setRodando(false)
          return 0
        }
        return r - 1
      })
    }, 1000)
    return () => clearInterval(id)
  }, [rodando])
  const alternar = () => {
    if (resta === 0) setResta(total)
    setRodando((v) => !v)
  }
  const reiniciar = (t) => {
    setRodando(false)
    setResta(t)
  }
  return { resta, rodando, alternar, reiniciar }
}

export const relogio = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`

/** Treinar em casa sem IA: a animação, o cronômetro e "Concluí" (conta na sequência). */
function TreinoGuiado({ e, uid, onFechar }) {
  const total = Math.max(1, e.minutos) * 60
  const { resta, rodando, alternar } = useCronometro(total)
  const [comecou, setComecou] = useState(false)
  const [feito, setFeito] = useState(false)
  const a = animacaoDe(e.id)

  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} onClick={(ev) => ev.stopPropagation()} role="dialog" aria-label={e.nome}>
        <div className={styles.dialogTopo}>
          <strong>{e.nome}</strong>
          <button type="button" onClick={onFechar} aria-label="Fechar">
            <X size={18} />
          </button>
        </div>
        {a && <QuadraAnimada animacao={a} />}
        <small>{e.descricao}</small>
        {e.dica && <small>Dica: {e.dica}</small>}
        {feito ? (
          <p className={styles.feito}>Boa! Conta na sua sequência.</p>
        ) : (
          <>
            <div className={`${styles.relogio} ${resta === 0 ? styles.relogioFim : ''}`}>{relogio(resta)}</div>
            <div className={styles.acoes}>
              <button
                type="button"
                className={styles.botaoContorno}
                onClick={() => {
                  alternar()
                  setComecou(true)
                }}
              >
                {rodando ? 'Pausar' : comecou && resta > 0 && resta < total ? 'Continuar' : 'Começar'}
              </button>
              <button
                type="button"
                className={styles.botaoCheio}
                disabled={!comecou}
                onClick={() => {
                  saveGuidedSession(uid, e, total - resta)
                  setFeito(true)
                }}
              >
                Concluí
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  )
}
