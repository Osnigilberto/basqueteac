// Gestão da associação no site. Espelho de MembersRepository.kt / GestaoRepository.kt.
'use client'

import { collection, deleteDoc, doc, getDoc, getDocs, increment, query, serverTimestamp, setDoc, Timestamp, updateDoc, where } from 'firebase/firestore'
import { acompanhar } from './sincronizar'
import { getChallenge, mergeBest } from './challenges'
import { db } from './firebase'
import { ORG_ID } from './categories'

const col = (nome) => collection(db, 'organizations', ORG_ID, nome)
const ref = (nome, id) => doc(db, 'organizations', ORG_ID, nome, id)

export const STATUS_AGUARDANDO = 'aguardando_responsavel'
const ORDEM = ['admin', 'tecnico', 'responsavel', 'atleta']
const NOMES = { admin: 'Administração', tecnico: 'Comissão técnica', responsavel: 'Responsável', atleta: 'Atleta' }
export const nomeFuncao = (r) => NOMES[r] || 'Atleta'
export const FUNCOES = ['atleta', 'tecnico', 'responsavel', 'admin']

/** "Administração · Atleta" */
export const rotuloFuncoes = (roles = []) =>
  [...roles].sort((a, b) => ORDEM.indexOf(a) - ORDEM.indexOf(b)).map(nomeFuncao).join(' · ')

/** Cadastro do usuário na associação (null se não é membro). */
export async function meuCadastro(uid) {
  try {
    const s = await getDoc(ref('members', uid))
    if (!s.exists()) return null
    const d = s.data()
    return {
      roles: d.roles?.length ? d.roles : ['atleta'],
      status: d.status || 'pendente',
      categoryIds: d.categoryIds || [],
      athleteIds: d.athleteIds || [],
    }
  } catch {
    return null
  }
}

const idade = (b) => {
  if (!b) return null
  const [a, m, d] = b.slice(0, 10).split('-').map(Number)
  const h = new Date()
  let i = h.getFullYear() - a
  if (h.getMonth() + 1 < m || (h.getMonth() + 1 === m && h.getDate() < d)) i--
  return i
}

export async function listarMembros() {
  const s = await getDocs(col('members'))
  return s.docs
    .map((d) => {
      const x = d.data()
      const nome = x.name || x.nickname || (x.email || '').split('@')[0] || 'Membro'
      return {
        uid: d.id, nome, email: x.email || '', foto: x.photoURL || '', birthDate: x.birthDate || null,
        idade: idade(x.birthDate), menor: typeof x.menor === 'boolean' ? x.menor : null,
        roles: x.roles?.length ? x.roles : ['atleta'], status: x.status || 'pendente',
        categoryIds: x.categoryIds || [], suggestedCategoryId: x.suggestedCategoryId || null,
        temConsentimento: x.consent != null, athleteIds: x.athleteIds || [],
      }
    })
    .sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'))
}

export async function todasCategorias() {
  const s = await getDocs(col('categories'))
  return s.docs.map((d) => ({ id: d.id, ...d.data(), name: d.data().name || d.id, active: d.data().active === true }))
    .sort((a, b) => (a.order ?? 0) - (b.order ?? 0))
}

/** Candidatos a filho: atletas sem conta + membros atletas. */
export async function candidatosFilhos() {
  const [a, m] = await Promise.all([getDocs(col('athletes')).catch(() => null), getDocs(col('members')).catch(() => null)])
  const l = [
    ...(a?.docs || []).map((d) => [d.id, d.data().name || 'Atleta']),
    ...(m?.docs || []).filter((d) => (d.data().roles?.length ? d.data().roles : ['atleta']).includes('atleta'))
      .map((d) => [d.id, d.data().name || (d.data().email || '').split('@')[0] || 'Atleta']),
  ]
  return l.sort((x, y) => x[1].localeCompare(y[1], 'pt-BR'))
}

/** Aprova/atualiza. Menor sem autorização fica aguardando o responsável. */
export async function salvarMembro(m, { roles, categoryIds, menor, athleteIds }, adminUid) {
  await setDoc(ref('members', m.uid), {
    roles, categoryIds,
    athleteIds: roles.includes('responsavel') ? athleteIds : [],
    menor,
    status: menor && !m.temConsentimento ? STATUS_AGUARDANDO : 'ativo',
    approvedBy: adminUid,
    approvedAt: serverTimestamp(),
  }, { merge: true })
}

export const descartarMembro = (uid) => deleteDoc(ref('members', uid))

/** Link de autorização do responsável (14 dias). Devolve o token. */
export async function criarLinkAutorizacao(uid, nomeAtleta, adminUid) {
  const b = crypto.getRandomValues(new Uint8Array(16))
  const token = [...b].map((x) => x.toString(16).padStart(2, '0')).join('')
  await setDoc(ref('consents', token), {
    memberUid: uid, athleteName: nomeAtleta, createdBy: adminUid, createdAt: serverTimestamp(),
    expiresAt: Timestamp.fromMillis(Date.now() + 14 * 86400000), status: 'pendente',
  })
  return token
}

// ------------------------------------------------------------ ferramentas da gestão

const pedacos = (l, n) => Array.from({ length: Math.ceil(l.length / n) }, (_, i) => l.slice(i * n, i * n + n))
export const hojeISO = (dias = 0) => new Date(Date.now() + dias * 86400000).toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' })
export const idadeDe = idade

/** Categorias que a pessoa gerencia: admin vê as abertas; técnico, as suas. */
export function minhasCategorias(eu, todas) {
  if (!eu) return []
  return eu.roles.includes('admin') ? todas.filter((c) => c.active) : todas.filter((c) => eu.categoryIds.includes(c.id))
}

export async function salvarCategoria(c) {
  await setDoc(ref('categories', c.id), {
    active: c.active,
    dias: (c.dias || '').trim() || 'A definir',
    local: (c.local || '').trim() || 'A definir',
    horario: (c.horario || '').trim(),
    foco: (c.foco || '').trim(),
    updatedAt: serverTimestamp(),
  }, { merge: true })
}

// convites
export async function listarConvites() {
  const s = await getDocs(col('invites'))
  return s.docs.map((d) => {
    const x = d.data()
    const expira = x.expiresAt?.toMillis ? x.expiresAt.toMillis() : null
    const ativo = x.active !== false
    return {
      codigo: d.id, categoryId: x.categoryId || '', label: x.label || '', ativo, expira, usos: x.uses || 0,
      criado: x.createdAt?.toMillis ? x.createdAt.toMillis() : 0,
      valido: ativo && (expira == null || expira > Date.now()),
    }
  }).sort((a, b) => b.criado - a.criado)
}

function novoCodigo() {
  const letras = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  return [...crypto.getRandomValues(new Uint8Array(8))].map((b) => letras[b % letras.length]).join('')
}

export async function criarConvite(categoryId, label, dias, uid) {
  const codigo = novoCodigo()
  await setDoc(ref('invites', codigo), {
    categoryId, label: label.trim(), active: true, uses: 0, createdBy: uid, createdAt: serverTimestamp(),
    expiresAt: Timestamp.fromMillis(Date.now() + dias * 86400000),
  })
  return codigo
}

export const desativarConvite = (codigo) => updateDoc(ref('invites', codigo), { active: false })

/** Quem ainda não é membro entra com o código (fica pendente). */
export async function usarConvite(digitado, user) {
  const codigo = digitado.trim().toUpperCase().replace(/[^A-Z0-9]/g, '')
  if (codigo.length < 6) return { erro: 'Código incompleto.' }
  let inv
  try { inv = await getDoc(ref('invites', codigo)) } catch { return { erro: 'Sem conexão. Tente de novo.' } }
  if (!inv.exists()) return { erro: 'Convite não encontrado. Confira o código.' }
  const x = inv.data()
  const expira = x.expiresAt?.toMillis?.()
  if (x.active === false || (expira && expira < Date.now())) return { erro: 'Este convite expirou. Peça um novo ao técnico.' }
  const cat = x.categoryId || ''
  try {
    await setDoc(ref('members', user.uid), {
      name: user.displayName || '', email: user.email || '', photoURL: user.photoURL || '',
      roles: ['atleta'], status: 'pendente', categoryIds: [], athleteIds: [],
      suggestedCategoryId: cat, inviteCode: codigo, createdAt: serverTimestamp(),
    })
    updateDoc(ref('invites', codigo), { uses: increment(1) }).catch(() => {})
    const c = await getDoc(ref('categories', cat)).catch(() => null)
    return { categoria: c?.data()?.name || cat }
  } catch {
    return { erro: 'Não foi possível usar o convite. Tente de novo.' }
  }
}

// atletas e turma
export async function atletasSemConta() {
  const s = await getDocs(col('athletes'))
  const l = await Promise.all(s.docs.map(async (d) => {
    const p = await getDoc(doc(db, 'organizations', ORG_ID, 'athletes', d.id, 'private', 'contato')).catch(() => null)
    const x = d.data()
    return {
      id: d.id, name: x.name || '', birthDate: x.birthDate || '', categoryIds: x.categoryIds || [],
      responsavel: p?.data()?.responsavel || '', telefone: p?.data()?.telefone || '',
    }
  }))
  return l.sort((a, b) => a.name.localeCompare(b.name, 'pt-BR'))
}

export async function salvarAtleta(a, uid) {
  const r = a.id ? ref('athletes', a.id) : doc(col('athletes'))
  const dados = { name: a.name.trim(), birthDate: a.birthDate, categoryIds: a.categoryIds, updatedAt: serverTimestamp() }
  if (!a.id) { dados.createdBy = uid; dados.createdAt = serverTimestamp() }
  await setDoc(r, dados, { merge: true })
  await setDoc(doc(db, 'organizations', ORG_ID, 'athletes', r.id, 'private', 'contato'),
    { responsavel: a.responsavel.trim(), telefone: a.telefone.trim(), updatedAt: serverTimestamp() }, { merge: true })
  return r.id
}

export async function excluirAtleta(id) {
  await deleteDoc(doc(db, 'organizations', ORG_ID, 'athletes', id, 'private', 'contato')).catch(() => {})
  await deleteDoc(ref('athletes', id))
}

/** Atletas das categorias: membros ativos com conta + atletas sem conta ("a:{id}"). */
export async function turma(categorias) {
  const set = new Set(categorias)
  const [ms, as] = await Promise.all([getDocs(col('members')).catch(() => null), getDocs(col('athletes')).catch(() => null)])
  const membros = (ms?.docs || []).map((d) => ({ id: d.id, x: d.data() })).filter(({ x }) => {
    const roles = x.roles?.length ? x.roles : ['atleta']
    return roles.includes('atleta') && (x.categoryIds || []).some((c) => set.has(c)) && x.status === 'ativo'
  })
  const perfis = await Promise.all(membros.map(({ id }) => getDoc(doc(db, 'users', id)).catch(() => null)))
  const comConta = membros.map(({ id, x }, i) => {
    const p = perfis[i]?.exists() ? perfis[i].data() : null
    return {
      // Nascimento do perfil primeiro: o members só guarda o do cadastro.
      id, uid: id, temConta: true, categoryIds: x.categoryIds || [], birthDate: p?.birthDate || x.birthDate || null,
      nome: p?.nickname || p?.name || x.name || x.nickname || 'Atleta', foto: p?.photoURL || x.photoURL || '',
    }
  })
  const semConta = (as?.docs || []).filter((d) => (d.data().categoryIds || []).some((c) => set.has(c))).map((d) => ({
    id: 'a:' + d.id, uid: null, temConta: false, categoryIds: d.data().categoryIds || [], birthDate: d.data().birthDate || null,
    nome: d.data().name || 'Atleta', foto: '',
  }))
  return [...comConta, ...semConta].sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'))
}

// chamada
export async function lerChamada(cat, data) {
  const s = await getDoc(ref('attendance', `${cat}_${data}`))
  if (!s.exists()) return null
  const x = s.data()
  return { presentes: x.presentes || [], observacao: x.observacao || '' }
}

export async function salvarChamada(cat, data, presentes, total, observacao, uid) {
  // Sem esperar o servidor: a chamada é feita no ginásio, muitas vezes sem sinal.
  await acompanhar(setDoc(ref('attendance', `${cat}_${data}`), {
    categoryId: cat, date: data, presentes, total, observacao: observacao.trim(), updatedBy: uid, updatedAt: serverTimestamp(),
  }))
}

export async function chamadasDesde(categorias, desde) {
  if (!categorias.length) return []
  const snaps = await Promise.all(pedacos(categorias, 10).map((p) => getDocs(query(col('attendance'), where('categoryId', 'in', p)))))
  return snaps.flatMap((s) => s.docs.map((d) => d.data())).filter((c) => c.date && c.date >= desde)
    .map((c) => ({ categoryId: c.categoryId, data: c.date, presentes: c.presentes || [] })).sort((a, b) => b.data.localeCompare(a.data))
}

/** Dias em que a pessoa estava na chamada de alguma turma dela (contam na sequência). */
export async function diasDePresenca(uid, categorias) {
  if (!uid || !categorias?.length) return []
  try {
    const l = await chamadasDesde(categorias, hojeISO(-400))
    return l.filter((c) => c.presentes.includes(uid)).map((c) => c.data)
  } catch {
    return []
  }
}

// planos
export async function planosDe(cat) {
  const s = await getDocs(query(col('plans'), where('categoryId', '==', cat)))
  return s.docs.map((d) => {
    return planoDoDoc(d)
  }).sort((a, b) => b.data.localeCompare(a.data))
}

const planoDoDoc = (d) => {
  const x = d.data()
  return {
    id: d.id, categoryId: x.categoryId, data: x.date || '', hora: x.hora || '', titulo: x.titulo || '', objetivo: x.objetivo || '', blocos: x.blocos || [],
    status: x.status || '', presentes: x.presentes ?? null, total: x.total ?? null,
  }
}

export async function planoPorId(id) {
  const s = await getDoc(ref('plans', id))
  return s.exists() ? planoDoDoc(s) : null
}

/** Finalizar treino: a chamada do dia e o plano marcado como realizado. Espelho de GestaoRepository.finalizarTreino. */
export async function finalizarTreino(p, presentes, total, observacao, uid) {
  await salvarChamada(p.categoryId, p.data, presentes, total, observacao, uid)
  await acompanhar(updateDoc(ref('plans', p.id), {
    status: 'realizado', realizadoEm: serverTimestamp(), presentes: presentes.length, total, updatedBy: uid, updatedAt: serverTimestamp(),
  }))
}

export async function salvarPlano(p, uid) {
  const r = p.id ? ref('plans', p.id) : doc(col('plans'))
  const dados = {
    categoryId: p.categoryId, date: p.data, hora: p.hora || '', titulo: p.titulo.trim(), objetivo: p.objetivo.trim(),
    blocos: p.blocos.filter((b) => b.nome.trim()).map((b) => ({ nome: b.nome.trim(), minutos: Number(b.minutos) || 0, descricao: (b.descricao || '').trim() })),
    updatedBy: uid, updatedAt: serverTimestamp(),
  }
  if (!p.id) { dados.createdBy = uid; dados.createdAt = serverTimestamp() }
  await setDoc(r, dados, { merge: true })
  return r.id
}

export const excluirPlano = (id) => deleteDoc(ref('plans', id))

// desafios e treinos
export async function recordesDe(uids) {
  const res = {}
  const snaps = await Promise.all(pedacos(uids, 30).map((p) => getDocs(query(collection(db, 'challenge_results'), where('uid', 'in', p))).catch(() => null)))
  snaps.forEach((s) => s?.docs.forEach((d) => {
    const r = d.data()
    const c = getChallenge(r.challengeId)
    if (c) res[r.uid] = mergeBest(res[r.uid] || {}, c, { value: r.value, stars: r.stars || 0 })
  }))
  return res
}

export async function treinosDe(uids, desdeMs) {
  const res = {}
  const snaps = await Promise.all(pedacos(uids, 30).map((p) => getDocs(query(collection(db, 'training_sessions'), where('uid', 'in', p))).catch(() => null)))
  snaps.forEach((s) => s?.docs.forEach((d) => {
    const x = d.data()
    if (x.mode === 'guiado') return
    const q = x.createdAt || x.timestamp
    if (q?.toMillis && q.toMillis() < desdeMs) return
    res[x.uid] = (res[x.uid] || 0) + 1
  }))
  return res
}

