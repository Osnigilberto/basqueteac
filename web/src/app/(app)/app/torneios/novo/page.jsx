'use client'

import { useEffect, useMemo, useState } from 'react'
import { useRouter } from 'next/navigation'
import { ArrowLeft, Plus, Shuffle, Trash2, Loader2, Check, X } from 'lucide-react'
import { useAuth } from '@/hooks/useAuth'
import { displayName } from '@/lib/format'
import { fetchGroupData, playerGameLog, computeAverages } from '@/lib/gameStats'
import { modalidade as achar } from '@/lib/modalidade'
import { FORMATOS, gerarPartidas, distribuirEmGrupos, sortearEquipes } from '@/lib/torneio'
import { criarTorneio, ehGestor } from '@/lib/torneioRepo'
import { avisarEvento } from '@/lib/notificacoes'
import EscolherNoMapa from '@/components/MapaPin/EscolherNoMapa'
import styles from '../torneios.module.css'

const MODS = ['3x3', '3x3-sub12', '5x5', 'mini']
const NOMES = ['Branco', 'Preto', 'Vermelho', 'Azul', 'Verde', 'Amarelo', 'Laranja', 'Roxo', 'Cinza', 'Dourado', 'Prata', 'Vinho', 'Celeste', 'Marrom', 'Rosa', 'Grafite']
const nomeEquipe = (i) => `Equipe ${NOMES[i] || i + 1}`
const novoId = () => Math.random().toString(36).slice(2, 10)

function Contador({ titulo, sub, valor, min, max, onChange }) {
  return (
    <div className={styles.contador}>
      <div>
        {titulo}
        {sub && <small>{sub}</small>}
      </div>
      <div className={styles.passos}>
        <button type="button" className={styles.passo} disabled={valor <= min} onClick={() => onChange(valor - 1)}>−</button>
        <span className={styles.valor}>{valor}</span>
        <button type="button" className={styles.passo} disabled={valor >= max} onClick={() => onChange(valor + 1)}>+</button>
      </div>
    </div>
  )
}

export default function NovoTorneioPage() {
  const router = useRouter()
  const { user, loading } = useAuth()
  const [gestor, setGestor] = useState(null)
  const [grupo, setGrupo] = useState(null) // { profiles, games }

  const [nome, setNome] = useState('')
  const [local, setLocal] = useState('')
  const [ponto, setPonto] = useState(null)
  const [data, setData] = useState('')
  const [hora, setHora] = useState('')
  const [modId, setModId] = useState('3x3')
  const [porEquipe, setPorEquipe] = useState(4)
  const [fmt, setFmt] = useState('grupos')
  const [grupos, setGrupos] = useState(2)
  const [classificam, setClassificam] = useState(2)
  const [extras, setExtras] = useState(0)
  const [turnos, setTurnos] = useState(1)
  const [terceiro, setTerceiro] = useState(true)
  const [equipes, setEquipes] = useState([])
  const [equilibrado, setEquilibrado] = useState(true)
  const [semente, setSemente] = useState(1)
  const [editando, setEditando] = useState(null)
  const [montando, setMontando] = useState(false)
  const [salvando, setSalvando] = useState(false)

  useEffect(() => {
    if (!loading && !user) router.push('/app')
  }, [loading, user, router])

  useEffect(() => {
    if (!user) return
    ehGestor(user.uid).then(setGestor)
    fetchGroupData().then(setGrupo).catch(() => setGrupo({ profiles: {}, games: [] }))
  }, [user])

  const mod = achar(modId)
  const tres = modId.startsWith('3x3')
  const minPorEquipe = tres ? 3 : 5
  const maxPorEquipe = tres ? 5 : 15

  const perfis = grupo?.profiles || {}
  const notas = useMemo(() => {
    if (!grupo) return {}
    return Object.fromEntries(
      Object.keys(grupo.profiles).map((uid) => [uid, computeAverages(playerGameLog(grupo.games, uid))?.points || 0])
    )
  }, [grupo])
  const forca = (e) => e.jogadores.reduce((s, u) => s + (notas[u] || 0), 0)

  const ordenadas = useMemo(() => {
    if (equilibrado) return [...equipes].sort((a, b) => forca(b) - forca(a))
    // embaralhado estável pela semente (troca a cada "Sortear de novo")
    let x = semente
    const rnd = () => ((x = (x * 9301 + 49297) % 233280) / 233280)
    return [...equipes].map((e) => [rnd(), e]).sort((a, b) => a[0] - b[0]).map(([, e]) => e)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [equipes, equilibrado, semente, notas])

  const nGrupos = fmt === 'grupos' ? Math.min(grupos, Math.max(1, Math.floor(equipes.length / 2))) : 1
  const distribuidas = useMemo(
    () => (fmt === 'grupos' ? distribuirEmGrupos(ordenadas, nGrupos) : ordenadas.map((e) => ({ ...e, grupo: fmt === 'pontos' ? 'A' : null }))),
    [ordenadas, nGrupos, fmt]
  )
  const tamanhos = Object.values(distribuidas.reduce((m, e) => ((m[e.grupo] = (m[e.grupo] || 0) + 1), m), {}))
  const menorGrupo = tamanhos.length ? Math.min(...tamanhos) : 0
  const vagas = nGrupos * classificam + extras
  const partidas = useMemo(
    () => (equipes.length < 2 ? [] : gerarPartidas(fmt, distribuidas, classificam, extras, turnos, terceiro && fmt !== 'pontos')),
    [distribuidas, fmt, classificam, extras, turnos, terceiro, equipes.length]
  )

  const falta = !nome.trim()
    ? 'Dê um nome ao torneio'
    : equipes.length < 2
      ? 'Cadastre pelo menos 2 equipes'
      : fmt === 'grupos' && menorGrupo < 2
        ? 'Cada grupo precisa de 2 equipes ou mais'
        : fmt === 'grupos' && classificam >= menorGrupo && nGrupos > 1
          ? 'Classificam mais equipes do que o menor grupo tem'
          : fmt === 'grupos' && vagas < 2
            ? 'Pelo menos 2 equipes precisam avançar'
            : fmt === 'grupos' && extras >= nGrupos && extras > 0
              ? 'Repescagem maior que o número de grupos'
              : null

  async function criar() {
    if (falta || salvando) return
    setSalvando(true)
    try {
      const id = await criarTorneio(
        {
          nome, local, endereco: ponto?.endereco || '', localGeo: ponto ? { lat: ponto.lat, lng: ponto.lng } : null, modalidade: modId, regras: mod.regras, formato: fmt, grupos: nGrupos, classificam, extras, turnos,
          terceiro: terceiro && fmt !== 'pontos', jogadoresPorEquipe: porEquipe,
          data: data ? new Date(`${data}T${hora || '12:00'}`).getTime() : null,
          hora: data && hora ? hora : null,
          equipes: distribuidas, partidas,
        },
        user.uid
      )
      avisarEvento('torneio', id)
      router.replace(`/app/torneios/${id}`)
    } catch (e) {
      console.error('[criar torneio]', e)
      alert('Não foi possível criar o torneio. Confira se você é admin ou técnico.')
      setSalvando(false)
    }
  }

  if (loading || !user) return null
  if (gestor === false) {
    return (
      <main className={styles.page}>
        <div className={styles.content}>
          <p className={styles.empty}>Só admin e técnicos criam torneios.</p>
        </div>
      </main>
    )
  }

  const usados = new Set(equipes.flatMap((e) => e.jogadores))

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button type="button" className={styles.back} onClick={() => router.back()} aria-label="Voltar">
          <ArrowLeft size={20} />
        </button>
        <h1 className={styles.title}>Novo torneio</h1>
      </header>

      <div className={styles.content}>
        <section className={styles.section}>
          <span className={styles.label}>Torneio</span>
          <input className={styles.input} placeholder="Nome (ex.: Copa Farmers 3x3)" value={nome} onChange={(e) => setNome(e.target.value)} />
          <input className={styles.input} placeholder="Nome do local (ex.: Pracinha)" value={local} onChange={(e) => setLocal(e.target.value)} />
          <EscolherNoMapa valor={ponto} onMudar={(p) => { setPonto(p); if (p && !local.trim()) setLocal(p.endereco.split(' · ')[0]) }} />
          <div style={{ display: 'flex', gap: 8 }}>
            <input className={styles.input} style={{ flex: 1, minWidth: 0 }} type="date" value={data} onChange={(e) => setData(e.target.value)} aria-label="Dia" />
            <input className={styles.input} style={{ width: 110 }} type="time" value={hora} onChange={(e) => setHora(e.target.value)} aria-label="Hora" />
          </div>
        </section>

        <section className={styles.section}>
          <span className={styles.label}>Modalidade</span>
          <div className={styles.chips}>
            {MODS.map((id) => (
              <button
                key={id}
                type="button"
                className={id === modId ? styles.chipOn : styles.chip}
                onClick={() => {
                  setModId(id)
                  setPorEquipe(id.startsWith('3x3') ? 4 : 10)
                }}
              >
                {achar(id).titulo}
              </button>
            ))}
          </div>
          <p className={styles.dica}>{mod.resumo}</p>
          <Contador
            titulo="Jogadores por equipe"
            sub={tres ? (porEquipe > 3 ? `3 em quadra + ${porEquipe - 3} reserva${porEquipe > 4 ? 's' : ''} (entra se alguém se machucar)` : 'Só os 3 em quadra, sem reserva') : `${mod.emQuadra} em quadra + ${porEquipe - 5} no banco`}
            valor={porEquipe}
            min={minPorEquipe}
            max={maxPorEquipe}
            onChange={setPorEquipe}
          />
        </section>

        <section className={styles.section}>
          <span className={styles.label}>Formato</span>
          {FORMATOS.map((f) => (
            <button key={f.id} type="button" className={f.id === fmt ? styles.opcaoOn : styles.opcao} onClick={() => setFmt(f.id)}>
              <strong>{f.titulo}</strong>
              <small>{f.resumo}</small>
            </button>
          ))}
          {fmt === 'grupos' && (
            <>
              <Contador
                titulo="Grupos"
                sub={nGrupos < grupos ? `Com ${equipes.length} equipes cabem ${nGrupos} grupo(s) de 2 ou mais` : grupos === 1 ? 'Grupo único' : `Grupos A a ${String.fromCharCode(64 + grupos)}`}
                valor={grupos}
                min={1}
                max={8}
                onChange={setGrupos}
              />
              <Contador titulo="Classificam por grupo" valor={classificam} min={1} max={4} onChange={setClassificam} />
              <Contador
                titulo="Repescagem"
                sub={extras ? `${extras} melhor(es) ${classificam + 1}º colocado(s) também avançam` : 'Nenhum extra avança'}
                valor={extras}
                min={0}
                max={Math.max(0, nGrupos - 1)}
                onChange={setExtras}
              />
            </>
          )}
          {fmt !== 'mata' && (
            <Contador titulo="Turnos" sub={turnos === 1 ? 'Só ida' : 'Ida e volta'} valor={turnos} min={1} max={2} onChange={setTurnos} />
          )}
          {fmt !== 'pontos' && (
            <label className={styles.contador}>
              <span>Disputa de 3º lugar</span>
              <input type="checkbox" checked={terceiro} onChange={(e) => setTerceiro(e.target.checked)} />
            </label>
          )}
          <p className={styles.dica}>
            {tres
              ? 'Desempate FIBA 3x3: vitórias, confronto direto, média de pontos (até 21 por jogo) e pontos marcados.'
              : 'Desempate FIBA: 2 pontos por vitória e 1 por derrota, confronto direto, saldo e pontos marcados.'}
          </p>
        </section>

        <section className={styles.section}>
          <span className={styles.label}>Equipes ({equipes.length})</span>
          {equipes.length === 0 && (
            <p className={styles.dica}>Cadastre cada equipe com nome e elenco, ou use Montar para sortear equipes equilibradas pela média de pontos (PPG).</p>
          )}
          {distribuidas.map((e) => (
            <div key={e.id} className={styles.equipe}>
              <div className={styles.equipeTop}>
                <strong style={{ flex: 1 }}>{e.nome}</strong>
                {fmt === 'grupos' && nGrupos > 1 && <span className={styles.tag}>Grupo {e.grupo}</span>}
                <button type="button" className={styles.secondary} onClick={() => setEditando(equipes.find((x) => x.id === e.id))}>Editar</button>
                <button type="button" className={styles.back} aria-label="Remover" onClick={() => setEquipes((l) => l.filter((x) => x.id !== e.id))}>
                  <Trash2 size={16} />
                </button>
              </div>
              <div className={styles.cardMeta}>
                {e.jogadores.length ? e.jogadores.map((u) => displayName(perfis[u])).join(', ') : 'Sem elenco'}
                {e.jogadores.length > 0 && ` · ${forca(e).toFixed(1)} PPG somados`}
              </div>
            </div>
          ))}
          <div className={styles.row}>
            <button type="button" className={styles.secondary} onClick={() => setEditando({ id: novoId(), nome: nomeEquipe(equipes.length), jogadores: [], nova: true })}>
              <Plus size={16} /> Adicionar equipe
            </button>
            <button type="button" className={styles.secondary} onClick={() => setMontando(true)}>
              <Shuffle size={16} /> Montar equipes
            </button>
          </div>
          {equipes.length > 1 && (
            <>
              <span className={styles.label}>Distribuição</span>
              <div className={styles.chips}>
                <button type="button" className={equilibrado ? styles.chipOn : styles.chip} onClick={() => setEquilibrado(true)}>Equilibrado (PPG)</button>
                <button type="button" className={!equilibrado ? styles.chipOn : styles.chip} onClick={() => { setEquilibrado(false); setSemente((s) => s + 1) }}>Sorteio</button>
              </div>
              <p className={styles.dica}>
                {equilibrado
                  ? 'As equipes mais fortes (soma do PPG do elenco) são espalhadas para não se enfrentarem cedo.'
                  : 'Ordem sorteada. Toque em Sorteio de novo para refazer.'}
              </p>
            </>
          )}
        </section>
      </div>

      <div className={styles.rodape}>
        <p className={falta ? styles.erro : ''}>{falta || `${partidas.filter((p) => p.fonteA !== 'bye' && p.fonteB !== 'bye').length} jogos serão gerados`}</p>
        <button type="button" className={styles.primary} disabled={!!falta || salvando} onClick={criar}>
          {salvando ? <Loader2 size={16} /> : <Check size={16} />} Criar torneio
        </button>
      </div>

      {editando && (
        <EditorEquipe
          equipe={editando}
          perfis={perfis}
          notas={notas}
          max={porEquipe}
          ocupados={usados}
          onFechar={() => setEditando(null)}
          onSalvar={(e) => {
            setEquipes((l) => (editando.nova ? [...l, { id: e.id, nome: e.nome, jogadores: e.jogadores }] : l.map((x) => (x.id === e.id ? { ...x, nome: e.nome, jogadores: e.jogadores } : x))))
            setEditando(null)
          }}
        />
      )}
      {montando && (
        <MontarEquipes
          perfis={perfis}
          notas={notas}
          porEquipe={porEquipe}
          onFechar={() => setMontando(false)}
          onMontar={(times) => {
            setEquipes(times.map((j, i) => ({ id: novoId(), nome: nomeEquipe(i), jogadores: j })))
            setEquilibrado(true)
            setMontando(false)
          }}
        />
      )}
    </main>
  )
}

function ListaJogadores({ perfis, notas, marcados, onToggle, bloqueados = new Set(), cheio = false }) {
  const [busca, setBusca] = useState('')
  const todos = Object.entries(perfis)
    .map(([uid, p]) => ({ uid, nome: displayName(p) }))
    .filter((p) => p.nome.toLowerCase().includes(busca.toLowerCase()))
    .sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'))
  return (
    <>
      <input className={styles.input} placeholder="Buscar jogador" value={busca} onChange={(e) => setBusca(e.target.value)} />
      <div className={styles.lista}>
        {todos.map((p) => {
          const on = marcados.includes(p.uid)
          const off = !on && (bloqueados.has(p.uid) || cheio)
          return (
            <button key={p.uid} type="button" disabled={off} className={on ? styles.listaItemOn : styles.listaItem} style={off ? { opacity: 0.4 } : undefined} onClick={() => onToggle(p.uid)}>
              <span>{p.nome}{bloqueados.has(p.uid) && !on ? ' (em outra equipe)' : ''}</span>
              <small>{(notas[p.uid] || 0).toFixed(1)} PPG</small>
            </button>
          )
        })}
      </div>
    </>
  )
}

function EditorEquipe({ equipe, perfis, notas, max, ocupados, onFechar, onSalvar }) {
  const [nome, setNome] = useState(equipe.nome)
  const [jog, setJog] = useState(equipe.jogadores)
  const bloqueados = new Set([...ocupados].filter((u) => !equipe.jogadores.includes(u)))
  const toggle = (u) => setJog((l) => (l.includes(u) ? l.filter((x) => x !== u) : [...l, u]))
  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>{equipe.nova ? 'Nova equipe' : 'Editar equipe'}</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <input className={styles.input} value={nome} onChange={(e) => setNome(e.target.value)} />
        <span className={styles.label}>Elenco ({jog.length}/{max})</span>
        <ListaJogadores perfis={perfis} notas={notas} marcados={jog} onToggle={toggle} bloqueados={bloqueados} cheio={jog.length >= max} />
        <button type="button" className={styles.primary} disabled={!nome.trim()} onClick={() => onSalvar({ id: equipe.id, nome: nome.trim(), jogadores: jog })}>
          Salvar equipe
        </button>
      </div>
    </div>
  )
}

function MontarEquipes({ perfis, notas, porEquipe, onFechar, onMontar }) {
  const [marcados, setMarcados] = useState([])
  const sugestao = Math.max(2, Math.ceil(marcados.length / porEquipe))
  const [qtd, setQtd] = useState(null)
  const n = qtd ?? sugestao
  const toggle = (u) => setMarcados((l) => (l.includes(u) ? l.filter((x) => x !== u) : [...l, u]))
  return (
    <div className={styles.overlay} onClick={onFechar}>
      <div className={styles.dialog} onClick={(e) => e.stopPropagation()}>
        <div className={styles.equipeTop}>
          <strong style={{ flex: 1 }}>Montar equipes</strong>
          <button type="button" className={styles.back} onClick={onFechar} aria-label="Fechar"><X size={18} /></button>
        </div>
        <p className={styles.dica}>Marque quem vai jogar. As equipes saem equilibradas pela média de pontos (PPG).</p>
        <ListaJogadores perfis={perfis} notas={notas} marcados={marcados} onToggle={toggle} />
        <Contador titulo="Equipes" sub={`${marcados.length} jogadores marcados`} valor={n} min={2} max={Math.max(2, Math.floor(marcados.length / 1))} onChange={setQtd} />
        <button type="button" className={styles.primary} disabled={marcados.length < 2} onClick={() => onMontar(sortearEquipes(marcados, n, notas))}>
          <Shuffle size={16} /> Montar {n} equipes
        </button>
      </div>
    </div>
  )
}
