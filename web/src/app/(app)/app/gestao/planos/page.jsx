'use client'

import { useEffect, useState } from 'react'
import { Plus, Trash2, X, Lightbulb, Sparkles, PlayCircle } from 'lucide-react'
import { NIVEIS, FUNDAMENTOS, nivelDaCategoria, tipoDoBloco, exerciciosPara, adicionarAoBloco, treinoSugerido, nomeFundamento, EXERCICIOS } from '@/lib/exercicios'
import { animacaoDe } from '@/lib/animacoes'
import QuadraAnimada from '@/components/Quadra/QuadraAnimada'
import { useGestao } from '@/components/Gestao/useGestao'
import GestaoTela, { SeletorCategoria } from '@/components/Gestao/GestaoTela'
import { planosDe, salvarPlano, excluirPlano, hojeISO } from '@/lib/gestao'
import styles from '../../torneios/torneios.module.css'

const MODELO = [
  { nome: 'Aquecimento', minutos: 10, descricao: 'Corrida leve, mobilidade e drible em deslocamento' },
  { nome: 'Fundamentos', minutos: 25, descricao: '' },
  { nome: 'Jogo coletivo', minutos: 25, descricao: '' },
  { nome: 'Volta à calma', minutos: 5, descricao: 'Alongamento e conversa final' },
]
const dataBonita = (iso) => (iso ? new Date(`${iso}T12:00`).toLocaleDateString('pt-BR', { weekday: 'short', day: 'numeric', month: 'short' }) : '')
const minutos = (bs) => bs.reduce((s, b) => s + (Number(b.minutos) || 0), 0)

export default function PlanosPage() {
  const g = useGestao('tecnico')
  const [planos, setPlanos] = useState(null)
  const [editando, setEditando] = useState(null)
  const [versao, setVersao] = useState(0)
  useEffect(() => { if (g.cat) { setPlanos(null); planosDe(g.cat).then(setPlanos).catch(() => setPlanos([])) } }, [g.cat, versao])

  const hoje = hojeISO()
  const proximos = (planos || []).filter((p) => p.data >= hoje).sort((a, b) => a.data.localeCompare(b.data))
  const passados = (planos || []).filter((p) => p.data < hoje)
  const Cartao = ({ p }) => (
    <button type="button" className={styles.card} style={{ textAlign: 'left', cursor: 'pointer' }} onClick={() => setEditando(p)}>
      <span className={styles.cardTop} style={{ color: 'var(--color-accent)', fontSize: 'var(--font-size-sm)' }}>{dataBonita(p.data)}<span className={styles.tag}>{minutos(p.blocos)} min</span></span>
      <strong>{p.titulo || 'Treino'}</strong>
      {p.objetivo && <span className={styles.cardMeta}>{p.objetivo}</span>}
      <span className={styles.cardMeta}>{p.blocos.map((b) => `${b.nome} ${b.minutos}'`).join(' → ')}</span>
    </button>
  )

  return (
    <GestaoTela titulo="Planejar treino" g={g} precisaCategoria
      rodape={<button type="button" className={styles.primary} style={{ flex: 1 }} disabled={!g.cat} onClick={() => setEditando({ id: '', categoryId: g.cat, data: hoje, titulo: '', objetivo: '', blocos: MODELO })}><Plus size={16} /> Novo plano</button>}>
      <SeletorCategoria g={g} />
      {planos === null ? <p className={styles.empty}>Carregando...</p> : (
        <>
          {planos.length === 0 && <p className={styles.empty}>Nenhum plano ainda. Comece pelo modelo: aquecimento, fundamentos, jogo e volta à calma.</p>}
          {proximos.length > 0 && <span className={styles.label}>Próximos</span>}
          {proximos.map((p) => <Cartao key={p.id} p={p} />)}
          {passados.length > 0 && <span className={styles.label}>Anteriores</span>}
          {passados.map((p) => <Cartao key={p.id} p={p} />)}
        </>
      )}
      {editando && (
        <Editor key={editando.id + editando.data} p={editando} nivel={nivelDaCategoria(editando.categoryId)} onFechar={() => setEditando(null)}
          onSalvar={async (n) => { try { await salvarPlano(n, g.user.uid); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível salvar.') } }}
          onExcluir={async () => {
            if (!confirm(`Excluir o plano de ${dataBonita(editando.data)}? Ele será apagado de vez.`)) return
            try { await excluirPlano(editando.id); setEditando(null); setVersao((v) => v + 1) } catch { alert('Não foi possível excluir.') }
          }}
          onDuplicar={() => setEditando({ ...editando, id: '', data: hoje })} />
      )}
    </GestaoTela>
  )
}

function Editor({ p, nivel, onFechar, onSalvar, onExcluir, onDuplicar }) {
  const [data, setData] = useState(p.data)
  const [titulo, setTitulo] = useState(p.titulo)
  const [objetivo, setObjetivo] = useState(p.objetivo)
  const [blocos, setBlocos] = useState(p.blocos)
  const [sugerindo, setSugerindo] = useState(null) // índice do bloco ou 'treino'
  const [vendo, setVendo] = useState(null)
  const muda = (i, campo, v) => setBlocos((l) => l.map((b, j) => (j === i ? { ...b, [campo]: v } : b)))
  const nomeNivel = NIVEIS.find((n) => n.id === nivel)?.nome
  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialogLargo} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{p.id ? 'Editar plano' : 'Novo plano'} · {minutos(blocos)} min</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <button type="button" className={styles.secondary} onClick={() => setSugerindo('treino')}>
          <Sparkles size={16} /> Montar treino sugerido ({nomeNivel})
        </button>
        <div className={styles.dataTitulo}>
          <input className={styles.input} type="date" value={data} onChange={(e) => setData(e.target.value)} />
          <input className={styles.input} placeholder="Título (ex.: Arremesso após drible)" value={titulo} onChange={(e) => setTitulo(e.target.value)} />
        </div>
        <textarea className={styles.input} rows={2} placeholder="Objetivo: o que a turma deve sair sabendo" value={objetivo} onChange={(e) => setObjetivo(e.target.value)} />
        <span className={styles.label}>Blocos</span>
        <div className={styles.grade}>
        {blocos.map((b, i) => (
          <div key={i} className={styles.equipe}>
            <div className={styles.equipeTop}>
              <input className={styles.input} placeholder={`Bloco ${i + 1}`} value={b.nome} onChange={(e) => muda(i, 'nome', e.target.value)} />
              <input className={styles.input} style={{ width: 76 }} inputMode="numeric" placeholder="min" value={b.minutos || ''} onChange={(e) => muda(i, 'minutos', parseInt(e.target.value.replace(/\D/g, '').slice(0, 3), 10) || 0)} />
              <button type="button" className={styles.back} aria-label="Remover bloco" onClick={() => setBlocos((l) => l.filter((_, j) => j !== i))}><Trash2 size={16} /></button>
            </div>
            <textarea className={styles.input} rows={b.descricao && b.descricao.length > 120 ? 5 : 2} placeholder="Exercícios" value={b.descricao} onChange={(e) => muda(i, 'descricao', e.target.value)} />
            {animadosNoTexto(b.descricao).length > 0 && (
              <div className={styles.chips}>
                {animadosNoTexto(b.descricao).map((e) => <button key={e.id} type="button" className={styles.chip} onClick={() => setVendo(e)}><PlayCircle size={14} style={{ verticalAlign: -2 }} /> {e.nome}</button>)}
              </div>
            )}
            <button type="button" className={styles.secondary} onClick={() => setSugerindo(i)}><Lightbulb size={16} /> Sugerir exercícios</button>
          </div>
        ))}
        </div>
        <button type="button" className={styles.secondary} onClick={() => setBlocos((l) => [...l, { nome: '', minutos: 10, descricao: '' }])}><Plus size={16} /> Adicionar bloco</button>
        <button type="button" className={styles.primary} disabled={!blocos.some((b) => b.nome.trim())} onClick={() => onSalvar({ ...p, data, titulo, objetivo, blocos })}>Salvar plano</button>
        {p.id && (
          <div className={styles.row} style={{ justifyContent: 'space-between' }}>
            <button type="button" className={styles.secondary} onClick={onDuplicar}>Usar como modelo</button>
            <button type="button" className={styles.danger} onClick={onExcluir}>Excluir</button>
          </div>
        )}
      </div>

      {sugerindo === 'treino' && (
        <TreinoSugerido
          nivel={nivel}
          onFechar={() => setSugerindo(null)}
          onUsar={(t) => {
            setBlocos(t.blocos)
            if (!titulo.trim()) setTitulo(t.titulo)
            if (!objetivo.trim()) setObjetivo(t.objetivo)
            setSugerindo(null)
          }}
        />
      )}
      {vendo && <JanelaQuadra ex={vendo} onFechar={() => setVendo(null)} />}
      {typeof sugerindo === 'number' && blocos[sugerindo] && (
        <Sugestoes
          nivel={nivel}
          bloco={blocos[sugerindo]}
          onFechar={() => setSugerindo(null)}
          onEscolher={(ex) => setBlocos((l) => l.map((b, j) => (j === sugerindo ? adicionarAoBloco(b, ex) : b)))}
        />
      )}
    </div>
  )
}

/** Lista de exercícios do banco para um bloco (filtra pelo nível da turma). */
function Sugestoes({ nivel, bloco, onFechar, onEscolher }) {
  const tipo = tipoDoBloco(bloco.nome)
  const [fund, setFund] = useState(null)
  const [usados, setUsados] = useState([])
  const [vendo, setVendo] = useState(null)
  // os que têm animação na quadra vêm primeiro
  const lista = exerciciosPara(nivel, tipo, fund).sort((x, y) => (animacaoDe(y.id) ? 1 : 0) - (animacaoDe(x.id) ? 1 : 0))
  const fundsDoTipo = FUNDAMENTOS.filter((f) => exerciciosPara(nivel, tipo, f.id).length > 0)
  return (
    <div className={styles.overlay} style={{ zIndex: 610 }} onClick={(e) => { e.stopPropagation(); onFechar() }}>
      <div className={styles.dialogLargo} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>Exercícios · {bloco.nome || 'bloco'}</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <p className={styles.dica}>Toque para acrescentar ao bloco. O tempo do bloco passa a ser a soma dos exercícios escolhidos.</p>
        {fundsDoTipo.length > 1 && (
          <div className={styles.chips}>
            <button type="button" className={!fund ? styles.chipOn : styles.chip} onClick={() => setFund(null)}>Todos</button>
            {fundsDoTipo.map((f) => <button key={f.id} type="button" className={fund === f.id ? styles.chipOn : styles.chip} onClick={() => setFund(f.id)}>{f.nome}</button>)}
          </div>
        )}
        {lista.length === 0 && <p className={styles.empty}>Nenhum exercício para este bloco e nível.</p>}
        <div className={styles.grade}>
        {lista.map((e) => (
          <div key={e.id} className={styles.opcaoCaixa}>
            <button type="button" className={styles.opcao} style={usados.includes(e.id) ? { borderColor: 'var(--color-primary)' } : undefined}
              onClick={() => { onEscolher(e); setUsados((u) => [...u, e.id]) }}>
              <strong>{e.nome} · {e.minutos} min {usados.includes(e.id) ? '✓' : ''}</strong>
              <small>{nomeFundamento(e.fundamento)} · {e.material}</small>
              <small>{e.descricao}</small>
              {e.dica && <small><em>Dica: {e.dica}</em></small>}
            </button>
            {animacaoDe(e.id) && <button type="button" className={styles.verQuadra} onClick={() => setVendo(e)}><PlayCircle size={16} /> Ver na quadra</button>}
          </div>
        ))}
        </div>
        <button type="button" className={styles.primary} onClick={onFechar}>Pronto</button>
      </div>
      {vendo && <JanelaQuadra ex={vendo} onFechar={() => setVendo(null)} />}
    </div>
  )
}

/** Escolhe o foco do dia e monta o treino inteiro com o banco de exercícios. */
function TreinoSugerido({ nivel, onFechar, onUsar }) {
  const focos = FUNDAMENTOS.filter((f) => f.id !== 'fisico' && f.id !== 'coletivo')
  const [foco, setFoco] = useState(focos[0].id)
  const [t, setT] = useState(() => treinoSugerido(nivel, focos[0].id))
  const trocar = (f) => { setFoco(f); setT(treinoSugerido(nivel, f)) }
  return (
    <div className={styles.overlay} style={{ zIndex: 610 }} onClick={(e) => { e.stopPropagation(); onFechar() }}>
      <div className={styles.dialogLargo} style={{ maxHeight: '90vh', overflowY: 'auto' }} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>Treino sugerido · {t.blocos.reduce((s, b) => s + b.minutos, 0)} min</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <span className={styles.label}>Foco do dia</span>
        <div className={styles.chips}>
          {focos.map((f) => <button key={f.id} type="button" className={foco === f.id ? styles.chipOn : styles.chip} onClick={() => trocar(f.id)}>{f.nome}</button>)}
        </div>
        <div className={styles.grade}>
        {t.blocos.map((b) => (
          <div key={b.nome} className={styles.equipe}>
            <strong>{b.nome} · {b.minutos} min</strong>
            <small className={styles.dica} style={{ whiteSpace: 'pre-line' }}>{b.descricao}</small>
          </div>
        ))}
        </div>
        <div className={styles.row}>
          <button type="button" className={styles.secondary} onClick={() => setT(treinoSugerido(nivel, foco))}><Sparkles size={16} /> Sortear outro</button>
          <button type="button" className={styles.primary} style={{ flex: 1 }} onClick={() => onUsar(t)}>Usar este treino</button>
        </div>
        <p className={styles.dica}>Substitui os blocos do plano. Dá para editar tudo depois.</p>
      </div>
    </div>
  )
}

/** Exercícios do banco, com animação, citados no texto do bloco. */
function animadosNoTexto(texto) {
  if (!texto) return []
  return EXERCICIOS.filter((e) => animacaoDe(e.id) && texto.includes(`${e.nome} (`))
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
