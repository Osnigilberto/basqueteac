'use client'

// Editor de plano em grade (Gestão → Planejar treino). Espelho de EditorPlano em
// android/.../ui/gestao/Gestao.kt: 4 etapas, chips de fundamento, grade 2 por linha;
// toque marca (mostra a ordem) e toque de novo desmarca. Ao salvar vira um bloco por etapa.

import { useMemo, useState } from 'react'
import { Trash2, X, Sparkles, PlayCircle } from 'lucide-react'
import { NIVEIS, FUNDAMENTOS, FOCOS, ETAPAS, exerciciosPara, treinoSugerido, nomeFundamento, exercicio, escolhasDe, alternar, montar, minutosDe } from '@/lib/exercicios'
import { animacaoDe } from '@/lib/animacoes'
import QuadraAnimada from '@/components/Quadra/QuadraAnimada'
import styles from '@/app/(app)/app/torneios/torneios.module.css'
import css from './EditorPlano.module.css'
import { horaDoTexto } from '@/lib/hora'

const minutos = (bs) => bs.reduce((s, b) => s + (Number(b.minutos) || 0), 0)

export default function Editor({ p, nivel, horario, onFechar, onSalvar, onExcluir, onDuplicar }) {
  const inicial = useMemo(() => escolhasDe(p.blocos), [p])
  const [data, setData] = useState(p.data)
  const [hora, setHora] = useState(p.hora || horaDoTexto(horario) || '')
  const [titulo, setTitulo] = useState(p.titulo)
  const [objetivo, setObjetivo] = useState(p.objetivo)
  const [escolhas, setEscolhas] = useState(inicial.escolhas)
  const [extras, setExtras] = useState(inicial.extras)
  const [etapa, setEtapa] = useState(ETAPAS[0].id)
  const [fund, setFund] = useState(null)
  const [sugerindo, setSugerindo] = useState(false)
  const [vendo, setVendo] = useState(null)
  const nomeNivel = NIVEIS.find((n) => n.id === nivel)?.nome
  const marcados = escolhas[etapa] || []
  const funds = FUNDAMENTOS.filter((f) => exerciciosPara(nivel, etapa, f.id).length > 0)
  const doNivel = exerciciosPara(nivel, etapa, fund)
  // marcados de outro nível (plano antigo ou turma trocada) continuam aparecendo
  const lista = [...marcados.map(exercicio).filter((e) => e && !doNivel.includes(e) && (!fund || e.fundamento === fund)), ...doNivel]
  const blocos = montar(escolhas, extras)
  const total = minutos(blocos)
  const trocarEtapa = (id) => { setEtapa(id); setFund(null) }

  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialogLargo} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{p.id ? 'Editar plano' : 'Novo plano'} · {total} min</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <div className={styles.dataTitulo}>
          <div style={{ display: 'flex', gap: 'var(--spacing-sm)' }}>
            <input className={styles.input} style={{ flex: 1, minWidth: 0 }} type="date" value={data} onChange={(e) => setData(e.target.value)} aria-label="Dia do treino" />
            <input className={styles.input} style={{ width: 110 }} type="time" value={hora} onChange={(e) => setHora(e.target.value)} aria-label="Hora do treino" />
          </div>
          <input className={styles.input} placeholder="Título (ex.: Arremesso após drible)" value={titulo} onChange={(e) => setTitulo(e.target.value)} />
        </div>
        <textarea className={styles.input} rows={2} placeholder="Objetivo: o que a turma deve sair sabendo" value={objetivo} onChange={(e) => setObjetivo(e.target.value)} />
        <button type="button" className={styles.secondary} onClick={() => setSugerindo(true)}>
          <Sparkles size={16} /> Montar treino sugerido ({nomeNivel})
        </button>

        <span className={styles.label}>Etapas</span>
        <div className={css.etapas}>
          {ETAPAS.map((et) => {
            const n = (escolhas[et.id] || []).length
            return (
              <button key={et.id} type="button" className={et.id === etapa ? css.etapaOn : css.etapa} onClick={() => trocarEtapa(et.id)} aria-pressed={et.id === etapa}>
                <strong>{et.nome}</strong>
                <small>{n === 0 ? 'nenhum exercício' : `${n} ${n === 1 ? 'exercício' : 'exercícios'} · ${minutosDe(escolhas, et.id)} min`}</small>
              </button>
            )
          })}
        </div>
        {funds.length > 1 && (
          <div className={styles.chips}>
            <button type="button" className={!fund ? styles.chipOn : styles.chip} onClick={() => setFund(null)}>Todos</button>
            {funds.map((f) => <button key={f.id} type="button" className={fund === f.id ? styles.chipOn : styles.chip} onClick={() => setFund(f.id)}>{f.nome}</button>)}
          </div>
        )}
        <p className={styles.dica}>Toque para marcar na ordem do treino; toque de novo para tirar.</p>
        {lista.length === 0 && <p className={styles.empty}>Nenhum exercício desta etapa para o nível da turma.</p>}
        <div className={css.grade}>
          {lista.map((e) => {
            const ordem = marcados.indexOf(e.id) + 1
            return (
              <div key={e.id} role="button" tabIndex={0} className={ordem ? css.cartaoOn : css.cartao} aria-pressed={!!ordem}
                onClick={() => setEscolhas((x) => alternar(x, e))}
                onKeyDown={(ev) => { if (ev.key === 'Enter' || ev.key === ' ') { ev.preventDefault(); setEscolhas((x) => alternar(x, e)) } }}>
                <span className={css.cartaoTopo}>
                  <strong>{e.nome}</strong>
                  {ordem > 0 && <span className={css.ordem}>{ordem}</span>}
                </span>
                <small>{e.minutos} min · {nomeFundamento(e.fundamento)}</small>
                {animacaoDe(e.id) && (
                  <button type="button" className={css.ver} onClick={(ev) => { ev.stopPropagation(); setVendo(e) }}>
                    <PlayCircle size={14} /> Ver na quadra
                  </button>
                )}
              </div>
            )
          })}
        </div>

        {extras.length > 0 && (
          <>
            <span className={styles.label}>Texto livre (plano antigo)</span>
            {extras.map((b, i) => (
              <div key={i} className={css.extra}>
                <div>
                  <strong>{b.nome || 'Bloco'}{b.minutos > 0 ? ` · ${b.minutos} min` : ''}</strong>
                  {b.descricao && <small>{b.descricao}</small>}
                </div>
                <button type="button" className={styles.back} aria-label="Remover bloco" onClick={() => setExtras((l) => l.filter((_, j) => j !== i))}><Trash2 size={16} /></button>
              </div>
            ))}
          </>
        )}

        <button type="button" className={styles.primary} disabled={blocos.length === 0} onClick={() => onSalvar({ ...p, data, hora, titulo, objetivo, blocos })}>Salvar plano</button>
        {p.id && (
          <div className={styles.row} style={{ justifyContent: 'space-between' }}>
            <button type="button" className={styles.secondary} onClick={onDuplicar}>Usar como modelo</button>
            <button type="button" className={styles.danger} onClick={onExcluir}>Excluir</button>
          </div>
        )}
      </div>

      {sugerindo && (
        <div className={styles.overlay} style={{ zIndex: 610 }} onClick={(e) => { e.stopPropagation(); setSugerindo(false) }}>
          <div className={styles.dialog} onClick={(e) => e.stopPropagation()}>
            <div className={styles.equipeTop}>
              <strong style={{ flex: 1 }}>Treino sugerido</strong>
              <button type="button" className={styles.back} onClick={() => setSugerindo(false)} aria-label="Fechar"><X size={18} /></button>
            </div>
            <p className={styles.dica}>Escolha o foco do dia. A grade fica marcada com 1 aquecimento, 3 fundamentos, 1 jogo e 1 volta à calma. Dá para trocar tudo depois.</p>
            <div className={styles.chips}>
              {FOCOS.map((f) => (
                <button key={f.id} type="button" className={styles.chip} onClick={() => {
                  const s = treinoSugerido(nivel, f.id)
                  setEscolhas(s.escolhas)
                  if (!titulo.trim()) setTitulo(s.titulo)
                  if (!objetivo.trim()) setObjetivo(s.objetivo)
                  trocarEtapa(ETAPAS[0].id)
                  setSugerindo(false)
                }}>{f.nome}</button>
              ))}
            </div>
          </div>
        </div>
      )}
      {vendo && <JanelaQuadra ex={vendo} onFechar={() => setVendo(null)} />}
    </div>
  )
}

/** O exercício animado na quadra. */
function JanelaQuadra({ ex, onFechar }) {
  return (
    <div className={styles.overlay} style={{ zIndex: 620 }} onClick={(e) => { e.stopPropagation(); onFechar() }}>
      <div className={styles.dialog} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{ex.nome}</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <QuadraAnimada animacao={animacaoDe(ex.id)} />
        <small className={styles.dica}>{ex.material} · {ex.minutos} min. {ex.descricao}</small>
      </div>
    </div>
  )
}
