'use client'

import { useEffect, useMemo, useRef, useState } from 'react'
import { Pause, Play, RotateCcw } from 'lucide-react'
import { prepararAnimacao } from '@/lib/animacoes'
import styles from './QuadraAnimada.module.css'

const COR = { ataque: '#e8542b', apoio: '#138a6e', defesa: '#2457d6', tecnico: '#3b3f46' }
const PAUSA_NO_FIM = 1.2

/** Linhas de meia quadra com a cesta em cima (y cresce para o meio da quadra). */
function MeiaQuadra({ espelho = false }) {
  const g = espelho ? 'translate(0 280) scale(1 -1)' : undefined
  const y3 = 16 + Math.sqrt(67.5 ** 2 - 66 ** 2)
  return (
    <g transform={g} fill="none" stroke="#fff" strokeWidth="0.8" strokeOpacity="0.85">
      <rect x="50.5" y="0" width="49" height="58" fill="#b8692f" fillOpacity="0.55" />
      <path d="M 57 58 A 18 18 0 0 0 93 58" />
      <path d="M 57 58 A 18 18 0 0 1 93 58" strokeDasharray="3 3" />
      <path d={`M 9 0 L 9 ${y3} A 67.5 67.5 0 0 0 141 ${y3} L 141 0`} />
      <path d="M 62.5 16 A 12.5 12.5 0 0 0 87.5 16" />
      <line x1="66" y1="12" x2="84" y2="12" strokeWidth="1.4" />
      <circle cx="75" cy="16" r="2.3" stroke="#ff7a3d" strokeWidth="1" strokeOpacity="1" />
    </g>
  )
}

/** instante: mostra a quadra parada nesse segundo (miniatura), sem controles. */
export default function QuadraAnimada({ animacao, instante = null }) {
  const linha = useMemo(() => prepararAnimacao(animacao), [animacao])
  const inteira = animacao.quadra === 'inteira'
  const alto = inteira ? 280 : 140
  const [t, setT] = useState(0)
  const [tocando, setTocando] = useState(true)
  const [velocidade, setVelocidade] = useState(1)
  const ref = useRef({ t: 0, ultimo: null })

  useEffect(() => {
    if (!tocando || instante != null) return
    let id
    const relogio = ref.current
    const passo = (agora) => {
      const r = relogio
      if (r.ultimo != null) {
        r.t += ((agora - r.ultimo) / 1000) * velocidade
        if (r.t > linha.fim + PAUSA_NO_FIM) r.t = 0
        setT(r.t)
      }
      r.ultimo = agora
      id = requestAnimationFrame(passo)
    }
    id = requestAnimationFrame(passo)
    return () => { cancelAnimationFrame(id); relogio.ultimo = null }
  }, [tocando, velocidade, linha, instante])

  const reiniciar = () => { ref.current.t = 0; setT(0); setTocando(true) }
  const tt = instante != null ? Math.min(instante, linha.fim) : Math.min(t, linha.fim)
  const bolas = linha.bolas(tt)

  return (
    <div className={styles.caixa}>
      <svg viewBox={`-6 -6 162 ${alto + 12}`} className={styles.quadra} role="img" aria-label="Exercício na quadra">
        <rect x="-6" y="-6" width="162" height={alto + 12} fill="#c98a52" />
        <rect x="0" y="0" width="150" height={alto} fill="none" stroke="#fff" strokeWidth="1" strokeOpacity="0.9" />
        <MeiaQuadra />
        {inteira ? (
          <>
            <MeiaQuadra espelho />
            <line x1="0" y1="140" x2="150" y2="140" stroke="#fff" strokeWidth="0.8" />
            <circle cx="75" cy="140" r="18" fill="none" stroke="#fff" strokeWidth="0.8" />
          </>
        ) : (
          <path d="M 57 140 A 18 18 0 0 1 93 140" fill="none" stroke="#fff" strokeWidth="0.8" />
        )}

        {linha.caminhos.map((c) => (
          <polyline key={c.id} points={c.pontos.map((p) => p.join(',')).join(' ')} fill="none"
            stroke={COR[c.tipo] || '#333'} strokeOpacity="0.45" strokeWidth="0.9" strokeDasharray="2.5 2" strokeLinejoin="round" />
        ))}

        {animacao.atores.map((a) => {
          const p = linha.posAtor(a.id, tt)
          if (!p) return null
          if (a.tipo === 'cone') {
            return <path key={a.id} d={`M ${p[0]} ${p[1] - 3.6} L ${p[0] + 3.2} ${p[1] + 2.4} L ${p[0] - 3.2} ${p[1] + 2.4} Z`} fill="#ffcc1a" stroke="#7a5a00" strokeWidth="0.6" />
          }
          return (
            <g key={a.id}>
              <circle cx={p[0]} cy={p[1]} r="5.4" fill={COR[a.tipo] || '#333'} stroke="#fff" strokeWidth="1" />
              {a.rotulo && <text x={p[0]} y={p[1] + 2.1} textAnchor="middle" fontSize="5.6" fontWeight="800" fill="#fff">{a.rotulo}</text>}
            </g>
          )
        })}

        {bolas.map((b) => {
          const r = Math.round((2.6 + b.voo * 1.6) * 100) / 100
          const quique = b.drible ? Math.abs(Math.sin(t * Math.PI * 2.6 + b.i * 1.3)) : 1
          return (
            <g key={b.i} transform={`translate(${b.p[0]} ${b.p[1] + (b.drible ? 2.5 - quique * 2.5 : 0)})`}>
              {b.voo > 0 && <ellipse cx="0" cy={Math.round((8 * b.voo + 2) * 100) / 100} rx="2.4" ry="1" fill="#000" fillOpacity={Math.round(25 * (1 - b.voo / 2)) / 100} />}
              <circle r={r} fill="#f2701d" stroke="#3a1a05" strokeWidth="0.6" />
              <path d={`M -${r} 0 H ${r} M 0 -${r} V ${r}`} stroke="#3a1a05" strokeWidth="0.4" />
            </g>
          )
        })}
      </svg>
      {instante == null && (<>
      <p className={styles.legenda}>{linha.legenda(tt) || ' '}</p>
      <div className={styles.controles}>
        <button type="button" className={styles.botao} onClick={() => setTocando((v) => !v)} aria-label={tocando ? 'Pausar' : 'Tocar'}>
          {tocando ? <Pause size={16} /> : <Play size={16} />}
        </button>
        <button type="button" className={styles.botao} onClick={reiniciar} aria-label="Recomeçar"><RotateCcw size={16} /></button>
        <div className={styles.barra}><div style={{ width: `${(tt / linha.fim) * 100}%` }} /></div>
        <button type="button" className={styles.botao} style={{ width: 'auto', padding: '0 10px' }} onClick={() => setVelocidade((v) => (v === 1 ? 0.5 : 1))}>
          {velocidade === 1 ? '1x' : '0,5x'}
        </button>
      </div>
      <div className={styles.legendaCores}>
        <span><i style={{ background: COR.ataque }} /> atletas</span>
        {animacao.atores.some((a) => a.tipo === 'apoio') && <span><i style={{ background: COR.apoio }} /> rebote / apoio</span>}
        {animacao.atores.some((a) => a.tipo === 'defesa') && <span><i style={{ background: COR.defesa }} /> defesa</span>}
        <span><i className={styles.tracejado} /> caminho</span>
      </div>
      </>)}
    </div>
  )
}
