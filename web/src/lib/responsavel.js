// Área do responsável: dados dos filhos vinculados (members/{uid}.athleteIds).
// Espelho de android/.../data/Responsavel.kt.
'use client'

import { collection, doc, getDoc, getDocs, query, where } from 'firebase/firestore'
import { db } from './firebase'
import { ORG_ID } from './categories'

const col = (nome) => collection(db, 'organizations', ORG_ID, nome)
const ref = (nome, id) => doc(db, 'organizations', ORG_ID, nome, id)
const hojeISO = (dias = 0) => {
  const d = new Date(Date.now() + dias * 86400000)
  return d.toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' }) // AAAA-MM-DD
}
const pedacos = (l, n) => Array.from({ length: Math.ceil(l.length / n) }, (_, i) => l.slice(i * n, i * n + n))

/** Ids dos filhos do usuário (vazio se ele não é responsável). */
export async function idsDosFilhos(uid) {
  try {
    const s = await getDoc(ref('members', uid))
    if (!s.exists()) return []
    const m = s.data()
    return (m.roles || []).includes('responsavel') ? m.athleteIds || [] : []
  } catch {
    return []
  }
}

/** Resumo para a lista (nome, foto, situação). */
export async function filhosResumo(ids) {
  const r = await Promise.all(ids.map((id) => lerBase(id).catch(() => null)))
  return r.filter(Boolean)
}

async function lerBase(id) {
  let s = await getDoc(ref('athletes', id)).catch(() => null)
  let temConta = false
  if (!s?.exists()) {
    s = await getDoc(ref('members', id)).catch(() => null)
    temConta = true
  }
  if (!s?.exists()) return null
  const d = s.data()
  let perfil = null
  if (temConta) {
    const u = await getDoc(doc(db, 'users', id)).catch(() => null)
    perfil = u?.exists() ? u.data() : null
  }
  const consent = d.consent || null
  const status = d.status || 'ativo'
  return {
    id,
    temConta,
    nome: perfil?.nickname || perfil?.name || d.name || 'Atleta',
    foto: perfil?.photoURL || d.photoURL || '',
    birthDate: d.birthDate || null,
    status,
    categoryIds: d.categoryIds || [],
    autorizadoEm: consent?.aceitoEm?.toDate ? consent.aceitoEm.toDate() : null,
    usoDeImagem: typeof consent?.usoDeImagem === 'boolean' ? consent.usoDeImagem : null,
    aguardando: status === 'aguardando_responsavel' || (d.menor === true && !consent),
  }
}

/** Tudo do filho: turmas, presença (90 dias), próximo treino e treinos com IA. */
export async function filhoCompleto(id) {
  const base = await lerBase(id)
  if (!base) return null
  const cats = base.categoryIds
  const chave = base.temConta ? id : `a:${id}`
  const desde = hojeISO(-90)
  const hoje = hojeISO()

  const [turmas, presencas, plano, treinos30] = await Promise.all([
    Promise.all(
      cats.map(async (c) => {
        const s = await getDoc(ref('categories', c)).catch(() => null)
        if (!s?.exists()) return null
        const x = s.data()
        return { id: c, nome: x.name || c, dias: x.dias || '', horario: x.horario || '', local: x.local || '' }
      })
    ).then((l) => l.filter(Boolean)),
    cats.length
      ? Promise.all(pedacos(cats, 10).map((p) => getDocs(query(col('attendance'), where('categoryId', 'in', p)))))
          .then((snaps) =>
            snaps
              .flatMap((s) => s.docs.map((d) => d.data()))
              .filter((a) => a.date && a.date >= desde)
              .map((a) => ({ data: a.date, presente: (a.presentes || []).includes(chave) }))
              .sort((a, b) => b.data.localeCompare(a.data))
          )
          .catch(() => [])
      : [],
    proximoPlanoDe(cats),
    base.temConta
      ? getDocs(query(collection(db, 'training_sessions'), where('uid', '==', id)))
          .then((s) => {
            const limite = Date.now() - 30 * 86400000
            return s.docs.filter((d) => {
              const q = d.data().createdAt || d.data().timestamp
              if (d.data().mode === 'guiado') return false
              return !q?.toMillis || q.toMillis() >= limite
            }).length
          })
          .catch(() => 0)
      : 0,
  ])
  return { ...base, turmas, presencas, plano, treinos30 }
}

export function idade(birthDate) {
  if (!birthDate) return null
  const [a, m, d] = birthDate.slice(0, 10).split('-').map(Number)
  const hoje = new Date()
  let i = hoje.getFullYear() - a
  if (hoje.getMonth() + 1 < m || (hoje.getMonth() + 1 === m && hoje.getDate() < d)) i--
  return i
}

/** Próximo treino planejado (hoje ou depois) entre as turmas dadas, ou null. */
export async function proximoPlanoDe(cats) {
  if (!cats?.length) return null
  const hoje = hojeISO()
  try {
    const snaps = await Promise.all(pedacos(cats, 10).map((p) => getDocs(query(col('plans'), where('categoryId', 'in', p)))))
    return (
      snaps
        .flatMap((s) => s.docs.map((d) => ({ id: d.id, ...d.data() })))
        .filter((p) => p.date && p.date >= hoje)
        .sort((a, b) => a.date.localeCompare(b.date))[0] || null
    )
  } catch {
    return null
  }
}

/**
 * Próximo treino do próprio usuário (Início do atleta): o plano e a turma dele
 * (nome, horário e local). null se não tem turma ou nada planejado.
 */
export async function meuProximoTreino(uid) {
  try {
    const s = await getDoc(ref('members', uid))
    if (!s.exists() || s.data().status === 'pendente') return null
    const plano = await proximoPlanoDe(s.data().categoryIds || [])
    if (!plano) return null
    const c = await getDoc(ref('categories', plano.categoryId)).catch(() => null)
    const x = c?.exists() ? c.data() : {}
    return { plano, turma: { nome: x.name || '', horario: x.horario || '', local: x.local || '' } }
  } catch {
    return null
  }
}

/** Todos os planos das turmas dadas (para a aba Treinos → Do time). */
export async function planosDasTurmas(cats) {
  if (!cats?.length) return []
  const snaps = await Promise.all(pedacos(cats, 10).map((p) => getDocs(query(col('plans'), where('categoryId', 'in', p)))))
  return snaps.flatMap((s) => s.docs.map((d) => ({ id: d.id, ...d.data() }))).filter((p) => p.date)
}
