'use client'

// Próximo treino planejado pela comissão, no Início do atleta: data, turma,
// objetivo e os blocos. Tocando abre os blocos e os exercícios animados na quadra.

import { useEffect, useState } from 'react'
import { ClipboardList, ChevronDown, PlayCircle, X } from 'lucide-react'
import { meuProximoTreino } from '@/lib/responsavel'
import { EXERCICIOS } from '@/lib/exercicios'
import { animacaoDe } from '@/lib/animacoes'
import QuadraAnimada from '@/components/Quadra/QuadraAnimada'
import styles from './ProximoTreino.module.css'

const DIAS = ['domingo', 'segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado']

/** "Hoje", "Amanhã" ou "quinta, 11/12" */
export function quandoTreino(iso) {
  const [a, m, d] = iso.split('-').map(Number)
  const dia = new Date(a, m - 1, d)
  const hoje = new Date()
  hoje.setHours(0, 0, 0, 0)
  const dif = Math.round((dia - hoje) / 86400000)
  if (dif === 0) return 'Hoje'
  if (dif === 1) return 'Amanhã'
  return `${DIAS[dia.getDay()]}, ${String(d).padStart(2, '0')}/${String(m).padStart(2, '0')}`
}

/** Exercícios do banco, com animação, citados no texto do bloco (mesma regra do Planejar treino). */
function animadosNoTexto(texto) {
  if (!texto) return []
  return EXERCICIOS.filter((e) => animacaoDe(e.id) && texto.includes(`${e.nome} (`))
}

export default function ProximoTreino({ uid }) {
  const [dados, setDados] = useState(null)

  useEffect(() => {
    if (!uid) return
    let vivo = true
    meuProximoTreino(uid).then((d) => vivo && setDados(d))
    return () => {
      vivo = false
    }
  }, [uid])

  return dados ? <CartaoProximoTreino plano={dados.plano} turma={dados.turma} /> : null
}

/** O cartão em si (separado da busca para dar para testar com dados de exemplo). */
export function CartaoProximoTreino({ plano, turma, titulo = 'Próximo treino', abertoAntes = false }) {
  const [aberto, setAberto] = useState(abertoAntes)
  const [vendo, setVendo] = useState(null)
  const blocos = plano.blocos || []
  const total = blocos.reduce((s, b) => s + (Number(b.minutos) || 0), 0)
  const quando = [quandoTreino(plano.date), turma.horario].filter(Boolean).join(' · ')

  return (
    <section className={styles.card}>
      <button type="button" className={styles.topo} onClick={() => setAberto((v) => !v)} aria-expanded={aberto}>
        <span className={styles.header}>
          <ClipboardList size={14} /> {titulo.toUpperCase()}
          {turma.nome && <span className={styles.turma}>{turma.nome}</span>}
        </span>
        <span className={styles.quando}>{quando}</span>
        <strong className={styles.titulo}>{plano.titulo || 'Treino'}</strong>
        {plano.objetivo && <span className={styles.objetivo}>{plano.objetivo}</span>}
        <span className={styles.meta}>
          {turma.local && <>{turma.local} · </>}
          {total > 0 && <>{total} min · </>}
          {blocos.length} {blocos.length === 1 ? 'bloco' : 'blocos'}
          <ChevronDown size={16} className={`${styles.seta} ${aberto ? styles.setaAberta : ''}`} />
        </span>
      </button>

      {aberto && (
        <ol className={styles.blocos}>
          {blocos.map((b, i) => (
            <li key={i}>
              <div className={styles.blocoTopo}>
                <strong>{b.nome}</strong>
                {b.minutos > 0 && <span>{b.minutos} min</span>}
              </div>
              {b.descricao && <p>{b.descricao}</p>}
              {animadosNoTexto(b.descricao).map((e) => (
                <button key={e.id} type="button" className={styles.verQuadra} onClick={() => setVendo(e)}>
                  <PlayCircle size={16} /> {e.nome} na quadra
                </button>
              ))}
            </li>
          ))}
        </ol>
      )}

      {vendo && (
        <div className={styles.overlay} onClick={() => setVendo(null)}>
          <div className={styles.dialog} onClick={(e) => e.stopPropagation()} role="dialog" aria-label={vendo.nome}>
            <div className={styles.dialogTopo}>
              <strong>{vendo.nome}</strong>
              <button type="button" onClick={() => setVendo(null)} aria-label="Fechar">
                <X size={18} />
              </button>
            </div>
            <QuadraAnimada animacao={animacaoDe(vendo.id)} />
            <small>
              {vendo.material} · {vendo.minutos} min. {vendo.descricao}
            </small>
          </div>
        </div>
      )}
    </section>
  )
}
