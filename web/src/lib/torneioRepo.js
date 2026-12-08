// Leitura e gestão dos torneios no navegador (Firestore do cliente).
// Mesmas operações do TorneioRepository do app.
'use client'

import {
  collection, doc, getDoc, getDocs, orderBy, query, runTransaction,
  serverTimestamp, Timestamp, updateDoc, deleteDoc, addDoc, writeBatch,
} from 'firebase/firestore'
import { db } from './firebase'
import { ORG_ID } from './categories'

const col = () => collection(db, 'organizations', ORG_ID, 'tournaments')
const ref = (id) => doc(db, 'organizations', ORG_ID, 'tournaments', id)

const EMPTY_STATS = { points: 0, rebounds: 0, assists: 0, blocks: 0, steals: 0, threePointers: 0, fouls: 0 }

/** Converte o documento (Timestamps viram milissegundos). */
export function lerTorneio(id, d) {
  if (!d) return null
  const ms = (v) => (v?.toMillis ? v.toMillis() : typeof v === 'number' ? v : null)
  return {
    id,
    nome: d.nome || 'Torneio',
    modalidade: d.modalidade || '3x3',
    regras: d.regras || null,
    formato: d.formato || 'grupos',
    grupos: d.grupos ?? 1,
    classificam: d.classificam ?? 2,
    extras: d.extras ?? 0,
    turnos: d.turnos ?? 1,
    terceiro: !!d.terceiro,
    jogadoresPorEquipe: d.jogadoresPorEquipe ?? null,
    local: d.local || '',
    endereco: d.endereco || '',
    localGeo: d.localGeo?.lat ? d.localGeo : null,
    data: ms(d.data),
    equipes: (d.equipes || []).map((e) => ({ id: e.id, nome: e.nome, jogadores: e.jogadores || [], grupo: e.grupo ?? null })),
    partidas: (d.partidas || []).map((p) => ({
      grupo: null, ordem: 0, gameId: null, placarA: null, placarB: null, ...p,
    })),
    createdBy: d.createdBy || null,
    encerrado: !!d.encerrado,
  }
}

export async function listarTorneios() {
  const snap = await getDocs(query(col(), orderBy('createdAt', 'desc')))
  return snap.docs.map((d) => lerTorneio(d.id, d.data()))
}

export async function lerUm(id) {
  const s = await getDoc(ref(id))
  return s.exists() ? lerTorneio(s.id, s.data()) : null
}

/** Placar dos jogos ligados às partidas: { gameId: { status, a, b } }. */
export async function placaresDe(t) {
  const ids = [...new Set(t.partidas.map((p) => p.gameId).filter(Boolean))]
  const pares = await Promise.all(
    ids.map(async (gid) => {
      try {
        const s = await getDoc(doc(db, 'games', gid))
        if (!s.exists()) return null
        const g = s.data()
        return [gid, { status: g.status || 'scheduled', a: g.teamA?.score ?? 0, b: g.teamB?.score ?? 0 }]
      } catch {
        return null
      }
    })
  )
  return Object.fromEntries(pares.filter(Boolean))
}

/** O usuário é admin ou técnico da associação? */
export async function ehGestor(uid) {
  try {
    const s = await getDoc(doc(db, 'organizations', ORG_ID, 'members', uid))
    const roles = s.exists() ? s.data().roles || [] : []
    return roles.includes('admin') || roles.includes('tecnico')
  } catch {
    return false
  }
}

const limpaPartida = (p) => ({
  id: p.id, fase: p.fase, grupo: p.grupo ?? null, rodada: p.rodada, ordem: p.ordem ?? 0,
  fonteA: p.fonteA, fonteB: p.fonteB, gameId: p.gameId ?? null, placarA: p.placarA ?? null, placarB: p.placarB ?? null,
})

export async function criarTorneio(t, uid) {
  const r = await addDoc(col(), {
    nome: t.nome.trim(),
    modalidade: t.modalidade,
    regras: t.regras,
    formato: t.formato,
    grupos: t.grupos,
    classificam: t.classificam,
    extras: t.extras,
    turnos: t.turnos,
    terceiro: t.terceiro,
    jogadoresPorEquipe: t.jogadoresPorEquipe,
    local: t.local.trim(),
    endereco: (t.endereco || '').trim(),
    localGeo: t.localGeo || null,
    data: t.data ? Timestamp.fromMillis(t.data) : null,
    hora: t.hora || null,
    equipes: t.equipes.map((e) => ({ id: e.id, nome: e.nome, jogadores: e.jogadores, grupo: e.grupo ?? null })),
    partidas: t.partidas.map(limpaPartida),
    encerrado: false,
    createdBy: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  })
  return r.id
}

/** Atualiza uma partida relendo o documento (outro aparelho pode ter mexido). */
export async function atualizarPartida(id, partidaId, muda) {
  await runTransaction(db, async (tx) => {
    const s = await tx.get(ref(id))
    const t = lerTorneio(s.id, s.data())
    if (!t) return
    const novas = t.partidas.map((p) => (p.id === partidaId ? muda(p) : p))
    tx.update(ref(id), { partidas: novas.map(limpaPartida), updatedAt: serverTimestamp() })
  })
}

export const encerrarTorneio = (id, encerrado) => updateDoc(ref(id), { encerrado, updatedAt: serverTimestamp() })
export const excluirTorneio = (id) => deleteDoc(ref(id))

/** Cria o jogo ao vivo da partida com as duas equipes escaladas e liga os dois. */
export async function criarJogoDaPartida(t, s, uid) {
  const a = t.equipes.find((e) => e.id === s.equipeA)
  const b = t.equipes.find((e) => e.id === s.equipeB)
  if (!a || !b) throw new Error('Equipes ainda indefinidas')
  const g = doc(collection(db, 'games'))
  const batch = writeBatch(db)
  batch.set(g, {
    date: Timestamp.now(),
    location: t.local || '',
    endereco: t.endereco || '',
    localGeo: t.localGeo || null,
    status: 'scheduled',
    targetScore: t.regras?.pontosVitoria ?? null,
    modalidade: t.modalidade,
    regras: t.regras,
    periodo: 1,
    gameType: 'teams',
    roster: [...a.jogadores, ...b.jogadores],
    teamA: { name: a.nome, score: 0, players: a.jogadores },
    teamB: { name: b.nome, score: 0, players: b.jogadores },
    torneio: { id: t.id, nome: t.nome, partida: s.partida.id },
    createdBy: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  })
  a.jogadores.forEach((u) => batch.set(doc(db, 'games', g.id, 'stats', u), { uid: u, team: 'A', ...EMPTY_STATS }))
  b.jogadores.forEach((u) => batch.set(doc(db, 'games', g.id, 'stats', u), { uid: u, team: 'B', ...EMPTY_STATS }))
  await batch.commit()
  await atualizarPartida(t.id, s.partida.id, (p) => ({ ...p, gameId: g.id }))
  return g.id
}
