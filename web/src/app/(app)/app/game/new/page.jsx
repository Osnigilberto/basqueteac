'use client'

import { useEffect, useMemo, useState } from 'react'
import { useRouter } from 'next/navigation'
import Image from 'next/image'
import { collection, doc, getDocs, limit, orderBy, query, serverTimestamp, Timestamp, writeBatch } from 'firebase/firestore'
import { ArrowLeft, Loader2, Search, CalendarDays, Settings2, Shirt, Users, Check, BookOpen, MapPin } from 'lucide-react'
import Link from 'next/link'
import { modalidade as achar, resumoRegras, OPCOES_PONTOS, OPCOES_MINUTOS, OPCOES_POSSE } from '@/lib/modalidade'
import { useAuth } from '@/hooks/useAuth'
import { db } from '@/lib/firebase'
import { displayName, nextHalfHour, toDateInput } from '@/lib/format'
import { fetchGroupData, invalidateGroupData } from '@/lib/gameStats'
import { avisarEvento } from '@/lib/notificacoes'
import { enderecoCompleto } from '@/lib/local'
import styles from './page.module.css'
import AppBrand from '@/components/AppBrand/AppBrand'

const TEAM_PRESETS = [
  ['Time Branco', 'Time Preto'],
  ['Time Verde', 'Time Amarelo'],
  ['Time Azul', 'Time Vermelho'],
]

const EMPTY_STATS = { points: 0, rebounds: 0, assists: 0, blocks: 0, steals: 0, threePointers: 0, fouls: 0 }

/** Modalidades na ordem da tela (o 3x3 sub-12 é uma chave dentro do 3x3). */
const OPCOES = ['3x3', '5x5', 'mini', 'racha', '1x1'].map(achar)
const rotulo = (v, sufixo) => (v == null ? 'Sem' : `${v}${sufixo}`)

function Avatar({ player, size = 32 }) {
  const name = displayName(player)
  return player?.photoURL ? (
    <Image src={player.photoURL} alt={name} width={size} height={size} className={styles.playerAvatar} />
  ) : (
    <span className={styles.avatarFallback} style={{ width: size, height: size }}>
      {name.charAt(0)}
    </span>
  )
}

/** Hoje e amanhã no formato do <input type="date"> */
function todayAndTomorrow() {
  const now = new Date()
  const next = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1)
  return { today: toDateInput(now), tomorrow: toDateInput(next) }
}

/** "hoje 19:30", "amanhã 08:00" ou "12/10 19:30" */
function whenLabel(date, time, { today, tomorrow }) {
  if (!date) return ''
  const day = date === today ? 'hoje' : date === tomorrow ? 'amanhã' : date.split('-').reverse().slice(0, 2).join('/')
  return `${day} ${time}`
}

export default function NewGame() {
  const router = useRouter()
  const { user, loading } = useAuth()

  const [defaults] = useState(() => nextHalfHour())
  const [days] = useState(todayAndTomorrow)
  const [date, setDate] = useState(defaults.date)
  const [time, setTime] = useState(defaults.time)
  const [location, setLocation] = useState('')
  const [endereco, setEndereco] = useState('')
  const [recentLocations, setRecentLocations] = useState([])

  const [modId, setModId] = useState('3x3')
  const [sub12, setSub12] = useState(false)
  // Ajustes sobre o padrão da modalidade (pontos, minutos, posse)
  const [ajustes, setAjustes] = useState({})
  const mod = achar(modId === '3x3' && sub12 ? '3x3-sub12' : modId)
  const regras = { ...mod.regras, ...ajustes }
  const gameType = mod.umContraUm ? '1v1' : 'teams'
  const targetScore = regras.pontosVitoria
  function escolher(id, sub = false) {
    setModId(id)
    setSub12(sub)
    setAjustes({})
  }
  function ajustar(campo, v) {
    setAjustes((a) => {
      const novo = { ...a, [campo]: v }
      // 3x3: o tempo acompanha os pontos (21 → 10 min, 15 → 15 min...)
      if (campo === 'pontosVitoria' && mod.id.startsWith('3x3')) novo.minutos = v === 21 ? 10 : v
      return novo
    })
  }

  const [profiles, setProfiles] = useState(null)
  const [search, setSearch] = useState('')
  const [teamAName, setTeamAName] = useState('Time Branco')
  const [teamBName, setTeamBName] = useState('Time Preto')
  const [roster, setRoster] = useState({})
  const [duelPlayer1, setDuelPlayer1] = useState('')
  const [duelPlayer2, setDuelPlayer2] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (!loading && !user) router.push('/app')
  }, [loading, user, router])

  // Jogadores (perfis em cache, os mesmos do Stats) e locais usados recentemente
  useEffect(() => {
    if (!user) return
    async function load() {
      fetchGroupData()
        .then(({ profiles }) => setProfiles(profiles))
        .catch((error) => {
          console.error('[NewGame → jogadores]', error)
          setProfiles({})
        })
      try {
        const snap = await getDocs(query(collection(db, 'games'), orderBy('date', 'desc'), limit(20)))
        // locais já usados (nome + endereço), o mais recente primeiro
        const vistos = new Map()
        snap.docs.forEach((d) => {
          const { location: nome, endereco: end } = d.data()
          if (nome && (!vistos.has(nome) || (!vistos.get(nome) && end))) vistos.set(nome, end || '')
        })
        setRecentLocations([...vistos].slice(0, 4).map(([nome, end]) => ({ nome, endereco: end })))
      } catch (error) {
        console.error('[NewGame → locais]', error)
      }
    }
    load()
  }, [user])

  const players = useMemo(
    () =>
      Object.entries(profiles || {})
        .map(([uid, p]) => ({ uid, ...p }))
        .sort((a, b) => displayName(a).localeCompare(displayName(b), 'pt-BR')),
    [profiles]
  )

  const visiblePlayers = useMemo(() => {
    const term = search.trim().toLowerCase()
    if (!term) return players
    return players.filter((p) => `${displayName(p)} ${p.name || ''}`.toLowerCase().includes(term))
  }, [players, search])

  const rosterArray = Object.keys(roster).filter((uid) => roster[uid])

  function toggleRoster(uid) {
    setRoster((prev) => ({ ...prev, [uid]: !prev[uid] }))
  }

  function setAll(checked) {
    setRoster((prev) => ({ ...prev, ...Object.fromEntries(visiblePlayers.map((p) => [p.uid, checked])) }))
  }


  // O que falta para poder criar (mostrado na barra do rodapé)
  const missing = !date || !time
    ? 'Escolha a data e o horário'
    : !location.trim()
    ? 'Informe o local'
    : gameType === '1v1'
    ? !duelPlayer1 || !duelPlayer2
      ? 'Escolha os dois jogadores'
      : null
    : !teamAName.trim() || !teamBName.trim()
    ? 'Dê nome às duas equipes'
    : rosterArray.length < 2
    ? 'Escolha pelo menos 2 jogadores'
    : null

  async function handleSubmit(event) {
    event.preventDefault()
    if (missing || saving) return
    setSaving(true)

    try {
      const gameDateTime = Timestamp.fromDate(new Date(`${date}T${time}`))
      const batch = writeBatch(db)
      const gameRef = doc(collection(db, 'games'))
      const base = {
        date: gameDateTime,
        location: location.trim(),
        endereco: endereco.trim(),
        status: 'scheduled',
        targetScore,
        modalidade: mod.id,
        regras,
        periodo: 1,
        createdBy: user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      }

      if (gameType === '1v1') {
        batch.set(gameRef, {
          ...base,
          gameType: '1v1',
          teamA: { name: displayName(profiles[duelPlayer1]), score: 0, players: [duelPlayer1] },
          teamB: { name: displayName(profiles[duelPlayer2]), score: 0, players: [duelPlayer2] },
        })
        batch.set(doc(db, 'games', gameRef.id, 'stats', duelPlayer1), { uid: duelPlayer1, team: 'A', ...EMPTY_STATS })
        batch.set(doc(db, 'games', gameRef.id, 'stats', duelPlayer2), { uid: duelPlayer2, team: 'B', ...EMPTY_STATS })
      } else {
        batch.set(gameRef, {
          ...base,
          gameType: 'teams',
          roster: rosterArray,
          teamA: { name: teamAName.trim(), score: 0, players: [] },
          teamB: { name: teamBName.trim(), score: 0, players: [] },
        })
      }

      await batch.commit()
      avisarEvento('jogo', gameRef.id)
      invalidateGroupData()
      router.push(`/app/game/${gameRef.id}`)
    } catch (error) {
      console.error('[NewGame → criar]', error)
      alert('Não foi possível criar o jogo. Tente de novo.')
      setSaving(false)
    }
  }

  if (loading || !user) return null

  const { today, tomorrow } = days

  return (
    <main className={styles.page}>
      <header className={styles.header}>
        <button className={styles.backButton} onClick={() => router.back()} aria-label="Voltar">
          <ArrowLeft size={18} />
        </button>
        <AppBrand />
      </header>

      <form className={styles.content} onSubmit={handleSubmit}>
        <h1 className={styles.title}>Criar jogo</h1>

        {/* QUANDO E ONDE */}
        <section className={styles.card}>
          <div className={styles.cardHeader}>
            <CalendarDays size={14} /> QUANDO E ONDE
          </div>

          <div className={styles.chips}>
            <button
              type="button"
              className={`${styles.chip} ${date === today ? styles.chipActive : ''}`}
              onClick={() => setDate(today)}
            >
              Hoje
            </button>
            <button
              type="button"
              className={`${styles.chip} ${date === tomorrow ? styles.chipActive : ''}`}
              onClick={() => setDate(tomorrow)}
            >
              Amanhã
            </button>
          </div>

          <div className={styles.row}>
            <label className={styles.field}>
              <span className={styles.label}>Data</span>
              <input className={styles.input} type="date" value={date} onChange={(e) => setDate(e.target.value)} />
            </label>
            <label className={styles.field}>
              <span className={styles.label}>Horário</span>
              <input className={styles.input} type="time" value={time} onChange={(e) => setTime(e.target.value)} />
            </label>
          </div>

          <label className={styles.field}>
            <span className={styles.label}>Nome do local</span>
            <input
              className={styles.input}
              type="text"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
              placeholder="Ex.: Pracinha, Ginásio Municipal"
            />
          </label>
          {recentLocations.length > 0 && (
            <div className={styles.chips}>
              {recentLocations.map((place) => (
                <button
                  key={place.nome}
                  type="button"
                  className={`${styles.chip} ${location === place.nome ? styles.chipActive : ''}`}
                  onClick={() => { setLocation(place.nome); setEndereco(place.endereco) }}
                >
                  {place.nome}
                </button>
              ))}
            </div>
          )}
          <label className={styles.field}>
            <span className={styles.label}>Endereço (opcional)</span>
            <input
              className={styles.input}
              type="text"
              value={endereco}
              onChange={(e) => setEndereco(e.target.value)}
              placeholder="Rua, número, bairro"
              autoComplete="street-address"
            />
          </label>
          {endereco.trim().length > 5 && (
            <a className={`${styles.chip} ${styles.mapaLink}`} href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(enderecoCompleto(endereco))}`} target="_blank" rel="noopener noreferrer">
              <MapPin size={14} /> Conferir no mapa
            </a>
          )}
        </section>

        {/* MODALIDADE */}
        <section className={styles.card}>
          <div className={styles.cardHeader}>
            <Settings2 size={14} /> MODALIDADE
            <Link href={`/app/regras?aba=${mod.id}`} className={styles.headerLink}>
              <BookOpen size={14} /> Regras
            </Link>
          </div>
          <div className={styles.modGrid}>
            {OPCOES.map((m) => (
              <button
                key={m.id}
                type="button"
                className={`${styles.modCard} ${modId === m.id ? styles.modCardActive : ''}`}
                onClick={() => escolher(m.id, m.id === '3x3' ? sub12 : false)}
              >
                <b>{m.titulo}</b>
                <small>{m.resumo}</small>
              </button>
            ))}
          </div>
          {modId === '3x3' && (
            <label className={styles.switchRow}>
              <input type="checkbox" checked={sub12} onChange={(e) => escolher('3x3', e.target.checked)} />
              Adaptação sub-12 (FIBA): sem relógio de posse, sem bônus de faltas, sem pedido de tempo
            </label>
          )}
        </section>

        {/* REGRAS DO JOGO */}
        <section className={styles.card}>
          <div className={styles.cardHeader}>
            <BookOpen size={14} /> REGRAS DO JOGO
          </div>
          {[
            ['Pontos para vencer', 'pontosVitoria', OPCOES_PONTOS[mod.id], (v) => (v == null ? (regras.minutos ? 'Só tempo' : 'Livre') : `${v}`)],
            [regras.periodos > 1 ? 'Minutos por quarto' : 'Duração', 'minutos', OPCOES_MINUTOS[mod.id], (v) => rotulo(v, ' min')],
            ['Relógio de posse', 'posse', OPCOES_POSSE[mod.id], (v) => rotulo(v, 's')],
          ]
            .filter(([, , opcoes]) => opcoes && opcoes.length > 1)
            .map(([titulo, campo, opcoes, fmt]) => (
              <div className={styles.field} key={campo}>
                <span className={styles.label}>{titulo}</span>
                <div className={styles.chips}>
                  {opcoes.map((v) => (
                    <button
                      key={String(v)}
                      type="button"
                      className={`${styles.chip} ${regras[campo] === v ? styles.chipActive : ''}`}
                      onClick={() => ajustar(campo, v)}
                    >
                      {fmt(v)}
                    </button>
                  ))}
                </div>
              </div>
            ))}
          <ul className={styles.rulesList}>
            {resumoRegras(mod.id, regras).map((t) => (
              <li key={t}>{t}</li>
            ))}
          </ul>
          <p className={styles.hint}>O placar segue essas regras: relógio, faltas, pedidos de tempo e prorrogação.</p>
        </section>

        {gameType === 'teams' ? (
          <>
            {/* TIMES */}
            <section className={styles.card}>
              <div className={styles.cardHeader}>
                <Shirt size={14} /> TIMES
              </div>
              <div className={styles.teamsGrid}>
                <label className={styles.field}>
                  <span className={styles.teamBadgeA}>Equipe 1</span>
                  <input
                    className={styles.input}
                    type="text"
                    value={teamAName}
                    onChange={(e) => setTeamAName(e.target.value)}
                    placeholder="Ex: Time Branco, Lakers..."
                  />
                </label>
                <label className={styles.field}>
                  <span className={styles.teamBadgeB}>Equipe 2</span>
                  <input
                    className={styles.input}
                    type="text"
                    value={teamBName}
                    onChange={(e) => setTeamBName(e.target.value)}
                    placeholder="Ex: Time Preto, Celtics..."
                  />
                </label>
              </div>
              <div className={styles.chips}>
                {TEAM_PRESETS.map(([a, b]) => (
                  <button
                    key={a}
                    type="button"
                    className={`${styles.chip} ${teamAName === a && teamBName === b ? styles.chipActive : ''}`}
                    onClick={() => {
                      setTeamAName(a)
                      setTeamBName(b)
                    }}
                  >
                    {a.replace('Time ', '')} x {b.replace('Time ', '')}
                  </button>
                ))}
              </div>
            </section>

            {/* QUEM VAI JOGAR */}
            <section className={styles.card}>
              <div className={styles.cardHeader}>
                <Users size={14} /> QUEM VAI JOGAR
                <span className={styles.headerCount}>{rosterArray.length} confirmados</span>
              </div>

              <div className={styles.searchRow}>
                <div className={styles.searchBox}>
                  <Search size={16} />
                  <input
                    type="text"
                    placeholder="Buscar jogador..."
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                  />
                </div>
                <button type="button" className={styles.smallButton} onClick={() => setAll(true)}>
                  Todos
                </button>
                <button type="button" className={styles.smallButton} onClick={() => setAll(false)}>
                  Limpar
                </button>
              </div>

              {!profiles ? (
                <p className={styles.emptyText}>Carregando jogadores...</p>
              ) : visiblePlayers.length === 0 ? (
                <p className={styles.emptyText}>Nenhum jogador encontrado.</p>
              ) : (
                <div className={styles.playerGrid}>
                  {visiblePlayers.map((player) => (
                    <button
                      key={player.uid}
                      type="button"
                      className={`${styles.playerChip} ${roster[player.uid] ? styles.playerChipActive : ''}`}
                      onClick={() => toggleRoster(player.uid)}
                      aria-pressed={!!roster[player.uid]}
                    >
                      <Avatar player={player} />
                      <span className={styles.playerName}>{displayName(player)}</span>
                      {roster[player.uid] && <Check size={16} className={styles.playerCheck} />}
                    </button>
                  ))}
                </div>
              )}
              <p className={styles.hint}>Os times são montados (ou sorteados) na tela do jogo, antes de começar.</p>
            </section>
          </>
        ) : (
          /* 1×1 */
          <section className={styles.card}>
            <div className={styles.cardHeader}>
              <Users size={14} /> DUELO 1×1
            </div>
            {!profiles ? (
              <p className={styles.emptyText}>Carregando jogadores...</p>
            ) : (
              <div className={styles.duelGrid}>
                {[
                  ['Jogador 1', duelPlayer1, setDuelPlayer1, duelPlayer2, styles.teamBadgeA],
                  ['Jogador 2', duelPlayer2, setDuelPlayer2, duelPlayer1, styles.teamBadgeB],
                ].map(([label, value, setValue, other, badge]) => (
                  <div key={label} className={styles.field}>
                    <span className={badge}>{label}</span>
                    <div className={styles.duelList}>
                      {players
                        .filter((p) => p.uid !== other)
                        .map((p) => (
                          <button
                            key={p.uid}
                            type="button"
                            className={`${styles.playerChip} ${value === p.uid ? styles.playerChipActive : ''}`}
                            onClick={() => setValue(value === p.uid ? '' : p.uid)}
                          >
                            <Avatar player={p} size={28} />
                            <span className={styles.playerName}>{displayName(p)}</span>
                          </button>
                        ))}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </section>
        )}

        {/* BARRA FIXA */}
        <div className={styles.submitBar}>
          <span className={`${styles.submitSummary} ${missing ? styles.submitMissing : ''}`}>
            {missing ||
              (gameType === '1v1'
                ? `${mod.titulo} · ${displayName(profiles?.[duelPlayer1])} x ${displayName(profiles?.[duelPlayer2])} · ${whenLabel(date, time, days)}`
                : `${mod.titulo} · ${rosterArray.length} confirmados · ${whenLabel(date, time, days)}`)}
          </span>
          <button className={styles.submitButton} type="submit" disabled={!!missing || saving}>
            {saving && <Loader2 size={16} className={styles.spin} />}
            {saving ? 'Criando...' : 'Criar jogo'}
          </button>
        </div>
      </form>
    </main>
  )
}
