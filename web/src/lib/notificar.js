// Notificações push (FCM) — SÓ no servidor (rotas em app/api). Nunca importar em 'use client'.
//
// Aparelhos: organizations/{org}/dispositivos/{uid} = { tokens: [{ token, plataforma, em }] }.
// Coleção sem regra no firestore.rules: só o Admin SDK lê e grava (os tokens não ficam públicos).
// Quem recebe o aviso de uma turma: membros ativos da turma + responsáveis dos atletas dela.
import { FieldValue } from 'firebase-admin/firestore'
import { adminDb, adminMessaging } from './firebaseAdmin'
import { ORG_ID } from './categories'

const org = (db) => db.collection('organizations').doc(ORG_ID)

/** uid de quem chamou a rota (Authorization: Bearer <ID token do Firebase>), ou null. */
export async function quemChamou(request) {
  const h = request.headers.get('authorization') || ''
  if (!h.startsWith('Bearer ')) return null
  // accounts:lookup só responde para ID token válido e não expirado deste projeto.
  try {
    const r = await fetch(`https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${process.env.NEXT_PUBLIC_FIREBASE_API_KEY}`, {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ idToken: h.slice(7) }),
    })
    if (!r.ok) return null
    return (await r.json()).users?.[0]?.localId || null
  } catch {
    return null
  }
}

export async function membro(uid) {
  const s = await org(adminDb()).collection('members').doc(uid).get()
  if (!s.exists) return null
  const m = s.data()
  return { uid, roles: m.roles || [], status: m.status || 'pendente', categoryIds: m.categoryIds || [], athleteIds: m.athleteIds || [] }
}

export const ehComissao = (m) => m?.status === 'ativo' && m.roles.some((r) => r === 'admin' || r === 'tecnico')

/** Guarda o token do aparelho (até 5 por pessoa, o mais recente primeiro). */
export async function salvarDispositivo(uid, token, plataforma) {
  const ref = org(adminDb()).collection('dispositivos').doc(uid)
  const s = await ref.get()
  const outros = (s.exists ? s.data().tokens || [] : []).filter((t) => t.token !== token)
  await ref.set({ tokens: [{ token, plataforma, em: new Date() }, ...outros].slice(0, 5), atualizadoEm: FieldValue.serverTimestamp() })
}

export async function removerDispositivo(uid, token) {
  const ref = org(adminDb()).collection('dispositivos').doc(uid)
  const s = await ref.get()
  if (!s.exists) return
  await ref.update({ tokens: (s.data().tokens || []).filter((t) => t.token !== token) })
}

/** uids que recebem os avisos das turmas: membros ativos delas e responsáveis dos atletas delas. */
export async function pessoasDasTurmas(categorias) {
  const cats = new Set(categorias)
  const db = adminDb()
  const [membros, atletas] = await Promise.all([
    org(db).collection('members').where('status', '==', 'ativo').get(),
    org(db).collection('athletes').get(),
  ])
  const naTurma = (d) => (d.categoryIds || []).some((c) => cats.has(c)) || cats.has(d.categoryId)
  const filhos = new Set()
  atletas.docs.forEach((a) => naTurma(a.data()) && filhos.add(a.id))
  const uids = new Set()
  membros.docs.forEach((m) => {
    const d = m.data()
    if (naTurma(d)) { uids.add(m.id); filhos.add(m.id) }
  })
  membros.docs.forEach((m) => {
    const d = m.data()
    if ((d.roles || []).includes('responsavel') && (d.athleteIds || []).some((id) => filhos.has(id))) uids.add(m.id)
  })
  return [...uids]
}

/**
 * Envia { titulo, corpo, link } para os aparelhos das pessoas. `link` é um caminho do site
 * (ex.: /app/game/abc); o app Android abre o app e o navegador abre o link.
 * Tokens que o FCM recusa (app desinstalado) são apagados. Devolve quantos aparelhos receberam.
 */
export async function enviar(uids, { titulo, corpo, link = '/app' }) {
  if (!uids.length) return 0
  const db = adminDb()
  const refs = uids.map((u) => org(db).collection('dispositivos').doc(u))
  const docs = await db.getAll(...refs)
  const tokens = docs.flatMap((d) => (d.exists ? (d.data().tokens || []).map((t) => ({ uid: d.id, token: t.token })) : []))
  if (!tokens.length) return 0
  let enviados = 0
  const ruins = []
  for (let i = 0; i < tokens.length; i += 500) {
    const lote = tokens.slice(i, i + 500)
    const r = await (await adminMessaging()).sendEachForMulticast({
      tokens: lote.map((t) => t.token),
      notification: { title: titulo, body: corpo },
      data: { titulo, corpo, link },
      android: { priority: 'high', notification: { channelId: 'avisos', icon: 'ic_notificacao', color: '#0E3A1E' } },
      webpush: { fcmOptions: { link } },
    })
    enviados += r.successCount
    r.responses.forEach((x, j) => {
      const code = x.error?.code || ''
      if (code.includes('registration-token-not-registered') || code.includes('invalid-registration-token') || code.includes('invalid-argument')) ruins.push(lote[j])
    })
  }
  await Promise.all(ruins.map((t) => removerDispositivo(t.uid, t.token).catch(() => {})))
  return enviados
}

export const enviarParaTurmas = async (categorias, msg) => enviar(await pessoasDasTurmas(categorias), msg)

/** "AAAA-MM-DD" de hoje + dias, no fuso de Brasília. */
export const diaISO = (dias = 0) => new Date(Date.now() + dias * 86400000).toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' })
