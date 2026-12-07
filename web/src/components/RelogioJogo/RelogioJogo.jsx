'use client'

// Mesa do jogo: relógio de jogo (por período), relógio de posse e pedidos de
// tempo. Espelho de android/.../ui/jogo/Relogio.kt. O tempo corre neste
// aparelho; o período, as faltas e os pedidos ficam salvos no jogo.
// Use key={periodo} no pai: a cada período o relógio recomeça cheio e parado.

import { useEffect, useState } from 'react'
import { Play, Pause, SkipForward, Flag, Timer, PauseCircle } from 'lucide-react'
import { nomePeriodo, pedidosNaFase } from '@/lib/modalidade'
import styles from './RelogioJogo.module.css'

const mmss = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`

export default function RelogioJogo({ game, regras: r, onProximoPeriodo, onPedidoTempo, onEncerrar, buzina, apito }) {
  const periodo = game.periodo || 1
  const emProrrogacao = periodo > r.periodos
  const minutosPeriodo = emProrrogacao ? r.minutosProrrogacao : r.minutos
  const temJogo = minutosPeriodo != null
  const temPosse = r.posse != null

  const [jogo, setJogo] = useState((minutosPeriodo || 0) * 60)
  const [posse, setPosse] = useState(r.posse || 0)
  const [rodando, setRodando] = useState(false)
  const [tempo, setTempo] = useState(0)
  const [tempoDe, setTempoDe] = useState(null)

  useEffect(() => {
    if (!rodando) return
    const id = setInterval(() => {
      if (temJogo) setJogo((v) => Math.max(0, v - 1))
      if (temPosse) setPosse((v) => Math.max(0, v - 1))
    }, 1000)
    return () => clearInterval(id)
  }, [rodando, temJogo, temPosse])

  // Zerou o relógio de jogo ou o de posse: para e toca a buzina
  useEffect(() => {
    if (!rodando) return
    if ((temJogo && jogo === 0) || (temPosse && posse === 0)) {
      setRodando(false)
      buzina?.()
    }
  }, [jogo, posse, rodando, temJogo, temPosse, buzina])

  useEffect(() => {
    if (tempo <= 0) return
    const id = setTimeout(() => {
      setTempo((t) => {
        if (t <= 1) { buzina?.(); setTempoDe(null); return 0 }
        return t - 1
      })
    }, 1000)
    return () => clearTimeout(id)
  }, [tempo, buzina])

  const acabouPeriodo = temJogo && jogo === 0
  const ultimoRegular = periodo >= r.periodos
  const empatado = game.teamA.score === game.teamB.score
  const prorrogacaoPorPontos = emProrrogacao && r.pontosProrrogacao != null
  const porFase = pedidosNaFase(periodo, r, game.modalidade)

  function alternar() {
    if (rodando) setRodando(false)
    else if (!acabouPeriodo) {
      if (temPosse && posse === 0) setPosse(r.posse)
      setTempo(0)
      setRodando(true)
    }
    apito?.()
  }

  return (
    <section className={styles.mesa}>
      <div className={styles.topo}>
        <b>{nomePeriodo(periodo, r)}</b>
        {!ultimoRegular && !emProrrogacao && (
          <button type="button" className={styles.link} onClick={() => onProximoPeriodo(periodo + 1)}>
            Próximo <SkipForward size={14} />
          </button>
        )}
      </div>

      {prorrogacaoPorPontos && (
        <p className={styles.aviso}>
          Vence quem fizer {r.pontosProrrogacao} ponto{r.pontosProrrogacao > 1 ? 's' : ''} primeiro na prorrogação.
        </p>
      )}

      {tempo > 0 && (
        <div className={styles.pedido}>
          <PauseCircle size={18} />
          <span>Pedido de tempo · {tempoDe}</span>
          <b>{tempo}s</b>
          <button type="button" className={styles.link} onClick={() => { setTempo(0); setTempoDe(null) }}>Fim</button>
        </div>
      )}

      {temJogo || temPosse ? (
        <>
          <div className={styles.relogios}>
            {temJogo && (
              <div className={styles.relogio}>
                <small>Tempo de jogo</small>
                <span className={jogo > 0 && jogo <= 60 ? styles.alerta : ''}>{mmss(jogo)}</span>
              </div>
            )}
            {temPosse && (
              <div className={styles.relogio}>
                <small>Posse</small>
                <span className={posse <= 5 ? styles.alerta : styles.posse}>{posse}</span>
              </div>
            )}
            <button
              type="button"
              className={styles.play}
              onClick={alternar}
              disabled={acabouPeriodo}
              aria-label={rodando ? 'Parar' : 'Iniciar'}
            >
              {rodando ? <Pause size={28} /> : <Play size={28} />}
            </button>
          </div>
          {temPosse && (
            <div className={styles.botoes}>
              <button type="button" onClick={() => setPosse(r.posse)}>
                <Timer size={14} /> Posse {r.posse}s
              </button>
              {r.posseCurta && (
                <button type="button" onClick={() => setPosse(r.posseCurta)}>
                  <Timer size={14} /> Posse {r.posseCurta}s
                </button>
              )}
            </div>
          )}
        </>
      ) : (
        !prorrogacaoPorPontos && <p className={styles.aviso}>Jogo sem relógio. Encerre quando a partida terminar.</p>
      )}

      {porFase > 0 && (
        <>
          <small className={styles.rotulo}>Pedidos de tempo</small>
          <div className={styles.botoes}>
            {['A', 'B'].map((t) => {
              const time = t === 'A' ? game.teamA : game.teamB
              const restam = Math.max(0, porFase - (time.timeouts || 0))
              return (
                <button
                  key={t}
                  type="button"
                  disabled={restam === 0 || tempo > 0}
                  onClick={() => {
                    setRodando(false)
                    setTempoDe(time.name)
                    setTempo(r.duracaoTempo)
                    apito?.()
                    onPedidoTempo(t)
                  }}
                >
                  {time.name} · {restam}
                </button>
              )
            })}
          </div>
        </>
      )}

      {acabouPeriodo && (
        <div className={styles.fim}>
          {!ultimoRegular && !emProrrogacao ? (
            <button type="button" onClick={() => onProximoPeriodo(periodo + 1)}>
              Começar {nomePeriodo(periodo + 1, r).toLowerCase()}
            </button>
          ) : empatado && (r.minutosProrrogacao != null || r.pontosProrrogacao != null) ? (
            <button type="button" onClick={() => onProximoPeriodo(periodo + 1)}>
              Empate: começar prorrogação
            </button>
          ) : (
            <button type="button" onClick={onEncerrar}>
              <Flag size={16} /> Fim de jogo: encerrar e salvar
            </button>
          )}
        </div>
      )}
    </section>
  )
}
