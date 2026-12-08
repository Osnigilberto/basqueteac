'use client'

// Três gráficos pequenos lado a lado (um por medida, mesma escala de meses): presença %,
// pontos em jogos e desafios feitos. Barra por mês; o valor do mês atual fica escrito e
// os outros aparecem ao passar o dedo/mouse. Espelho de EvolucaoMensal em Evolucao.kt.

import { useState } from 'react'

const MEDIDAS = [
  { id: 'presenca', titulo: 'Presença', fmt: (v) => (v == null ? 'sem chamada' : `${v}%`), max: () => 100 },
  { id: 'pontos', titulo: 'Pontos em jogos', fmt: (v) => `${v} pts` },
  { id: 'desafios', titulo: 'Desafios', fmt: (v) => `${v}` },
]

export default function EvolucaoMensal({ dados, semConta = false }) {
  const medidas = semConta ? MEDIDAS.slice(0, 1) : MEDIDAS
  return (
    <div style={{ display: 'grid', gridTemplateColumns: `repeat(${medidas.length}, minmax(0, 1fr))`, gap: 12 }}>
      {medidas.map((m) => <Mini key={m.id} m={m} dados={dados} />)}
    </div>
  )
}

function Mini({ m, dados }) {
  const [foco, setFoco] = useState(null)
  const valores = dados.map((d) => d[m.id])
  const max = m.max ? m.max() : Math.max(1, ...valores.map((v) => v || 0))
  const i = foco ?? dados.length - 1
  const atual = dados[i]
  const H = 56
  return (
    <figure style={{ margin: 0, minWidth: 0 }} aria-label={`${m.titulo}: ${dados.map((d) => `${d.rotulo} ${m.fmt(d[m.id])}`).join(', ')}`}>
      <figcaption style={{ fontSize: 12, color: 'var(--color-text-secondary)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{m.titulo}</figcaption>
      <strong style={{ display: 'block', fontSize: 16, color: 'var(--color-text)' }}>
        {m.fmt(atual[m.id])} <small style={{ fontWeight: 400, color: 'var(--color-text-tertiary)' }}>{atual.rotulo}</small>
      </strong>
      <div style={{ display: 'flex', alignItems: 'flex-end', gap: 2, height: H, borderBottom: '1px solid var(--color-border)' }} onMouseLeave={() => setFoco(null)}>
        {dados.map((d, j) => {
          const v = d[m.id]
          const h = v == null ? 0 : Math.max(v > 0 ? 3 : 0, Math.round((v / max) * H))
          return (
            <button
              key={d.mes}
              type="button"
              title={`${d.rotulo}: ${m.fmt(v)}`}
              onMouseEnter={() => setFoco(j)}
              onFocus={() => setFoco(j)}
              onClick={() => setFoco(j)}
              style={{ flex: 1, height: '100%', display: 'flex', alignItems: 'flex-end', padding: 0, border: 0, background: 'transparent', cursor: 'pointer' }}
            >
              <span style={{ width: '100%', height: h, borderRadius: '4px 4px 0 0', background: 'var(--color-primary)', opacity: j === i ? 1 : 0.45 }} />
            </button>
          )
        })}
      </div>
      <div style={{ display: 'flex', gap: 2, fontSize: 10, color: 'var(--color-text-tertiary)' }}>
        {dados.map((d) => <span key={d.mes} style={{ flex: 1, textAlign: 'center' }}>{d.rotulo[0].toUpperCase()}</span>)}
      </div>
    </figure>
  )
}
