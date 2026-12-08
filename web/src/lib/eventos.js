// Avisos de eventos (treino, jogo, torneio) — SÓ no servidor.
//
// Cada evento guarda em `lembretes` (gravado só pelo Admin SDK):
//   avisado: chave do horário já anunciado ("novo"/"remarcado")
//   h3, m30: chave do horário cujo lembrete de 3 horas / 30 minutos já saiu
// A chave é o horário do evento ("2026-12-08T19:00"). Se o evento for remarcado a chave muda
// e os lembretes voltam a valer para o horário novo — nada sai em dobro.
import { adminDb } from './firebaseAdmin'
import { ORG_ID } from './categories'
import { enviar, pessoasDasTurmas } from './notificar'
import { horaDoTexto } from './hora'

const FUSO = '-03:00' // Brasília (sem horário de verão desde 2019)
const H3 = 3 * 3600000
const M30 = 30 * 60000

const org = (db) => db.collection('organizations').doc(ORG_ID)

export function refEvento(db, tipo, id) {
  if (tipo === 'treino') return org(db).collection('plans').doc(id)
  if (tipo === 'torneio') return org(db).collection('tournaments').doc(id)
  if (tipo === 'jogo') return db.collection('games').doc(id)
  return null
}

const hhmm = (ms) => new Date(ms).toLocaleTimeString('pt-BR', { timeZone: 'America/Sao_Paulo', hour: '2-digit', minute: '2-digit' })
const diaDe = (ms) => new Date(ms).toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' })
const msDe = (dia, hora) => Date.parse(`${dia}T${hora}:00${FUSO}`)

/** Texto do dia: "hoje", "amanhã" ou "sáb, 13/12". */
function quandoDia(dia) {
  const hoje = diaDe(Date.now())
  const amanha = diaDe(Date.now() + 86400000)
  if (dia === hoje) return 'hoje'
  if (dia === amanha) return 'amanhã'
  const d = new Date(`${dia}T12:00:00${FUSO}`)
  return d.toLocaleDateString('pt-BR', { timeZone: 'America/Sao_Paulo', weekday: 'short', day: '2-digit', month: '2-digit' }).replace('.', '')
}

/**
 * Lê o evento e devolve { tipo, id, ref, dados, inicio (ms ou null), dia, hora, chave, titulo, local, link, categoria }.
 * Treino sem hora no plano usa o horário da turma; sem nenhum, inicio = null (só o aviso de "novo" sai).
 */
export async function lerEvento(tipo, id) {
  const db = adminDb()
  const ref = refEvento(db, tipo, id)
  if (!ref) return null
  const s = await ref.get()
  if (!s.exists) return null
  return montar(tipo, s, db)
}

export async function montar(tipo, s, db = adminDb(), cacheTurmas = new Map()) {
  const d = s.data()
  const ev = { tipo, id: s.id, ref: s.ref, dados: d, inicio: null, dia: null, hora: null }
  if (tipo === 'treino') {
    let c = cacheTurmas.get(d.categoryId)
    if (c === undefined) {
      c = d.categoryId ? (await org(db).collection('categories').doc(d.categoryId).get()).data() || {} : {}
      cacheTurmas.set(d.categoryId, c)
    }
    ev.categoria = c
    ev.dia = d.date || null
    ev.hora = d.hora || horaDoTexto(c.horario)
    if (ev.dia && ev.hora) ev.inicio = msDe(ev.dia, ev.hora)
    ev.titulo = [c.name, d.titulo].filter(Boolean).join(' · ') || 'Treino'
    ev.local = c.local && c.local !== 'A definir' ? c.local : ''
    ev.link = '/app/training?aba=time'
  } else {
    const ts = tipo === 'jogo' ? d.date : d.data
    const ms = ts?.toMillis ? ts.toMillis() : null
    if (ms) {
      ev.inicio = ms
      ev.dia = diaDe(ms)
      ev.hora = tipo === 'torneio' && !d.hora ? null : hhmm(ms) // torneio antigo: só a data
      if (!ev.hora) ev.inicio = null
    }
    if (tipo === 'jogo') {
      ev.titulo = d.teamA?.name && d.teamB?.name ? `${d.teamA.name} x ${d.teamB.name}` : 'Jogo'
      ev.local = d.location || ''
      ev.link = `/app/game/${s.id}`
    } else {
      ev.titulo = d.nome || 'Torneio'
      ev.local = d.local || ''
      ev.link = `/app/torneios/${s.id}`
    }
  }
  ev.chave = ev.dia ? `${ev.dia}T${ev.hora || '--:--'}` : null
  return ev
}

/** Quem recebe: treino → turma (+ responsáveis); jogo/torneio → jogadores (+ responsáveis deles). */
export async function destinatarios(ev) {
  if (ev.tipo === 'treino') return ev.dados.categoryId ? pessoasDasTurmas([ev.dados.categoryId]) : []
  const d = ev.dados
  const jogadores = new Set(ev.tipo === 'jogo'
    ? [...(d.roster || []), ...(d.teamA?.players || []), ...(d.teamB?.players || [])]
    : (d.equipes || []).flatMap((e) => e.jogadores || []))
  if (!jogadores.size) return []
  const resp = await org(adminDb()).collection('members').where('roles', 'array-contains', 'responsavel').get()
  resp.docs.forEach((m) => {
    if ((m.data().athleteIds || []).some((a) => jogadores.has(a))) jogadores.add(m.id)
  })
  return [...jogadores]
}

const NOME = { treino: 'Treino', jogo: 'Jogo', torneio: 'Torneio' }

export function mensagem(ev, motivo) {
  const quando = `${quandoDia(ev.dia)}${ev.hora ? ` às ${ev.hora}` : ''}`
  const corpo = [ev.titulo, ev.local].filter(Boolean).join(' · ')
  const nome = NOME[ev.tipo]
  if (motivo === 'novo') return { titulo: `${nome} marcado: ${quando}`, corpo, link: ev.link }
  if (motivo === 'remarcado') return { titulo: `${nome} remarcado: ${quando}`, corpo, link: ev.link }
  if (motivo === 'm30') return { titulo: `${nome} em 30 minutos (${ev.hora})`, corpo, link: ev.link }
  return { titulo: `${nome} ${quando}`, corpo, link: ev.link }
}

/**
 * Chamado depois de criar ou editar o evento. Anuncia se for novo ou se o horário mudou;
 * se faltar pouco, já marca os lembretes que ficaram para trás.
 */
export async function anunciar(ev, exceto) {
  const l = ev.dados.lembretes || {}
  if (!ev.chave || l.avisado === ev.chave) return { motivo: null, enviados: 0 }
  const agora = Date.now()
  const passou = ev.inicio ? ev.inicio < agora : ev.dia < diaDe(agora)
  const novos = { avisado: ev.chave }
  if (ev.inicio && ev.inicio - agora <= H3) novos.h3 = ev.chave
  if (ev.inicio && ev.inicio - agora <= M30) novos.m30 = ev.chave
  await ev.ref.set({ lembretes: { ...l, ...novos } }, { merge: true })
  if (passou) return { motivo: null, enviados: 0 }
  const motivo = l.avisado ? 'remarcado' : 'novo'
  const uids = (await destinatarios(ev)).filter((u) => u !== exceto)
  return { motivo, enviados: await enviar(uids, mensagem(ev, motivo)) }
}

/** Lembretes de 3 h e 30 min dos eventos que começam nas próximas 3 horas. */
export async function lembretesPendentes() {
  const db = adminDb()
  const agora = Date.now()
  const ate = agora + H3
  const { Timestamp } = await import('firebase-admin/firestore')
  const [planos, jogos, torneios] = await Promise.all([
    org(db).collection('plans').where('date', 'in', [diaDe(agora), diaDe(ate)]).get(),
    db.collection('games').where('date', '>', Timestamp.fromMillis(agora)).where('date', '<=', Timestamp.fromMillis(ate)).get(),
    org(db).collection('tournaments').where('data', '>', Timestamp.fromMillis(agora)).where('data', '<=', Timestamp.fromMillis(ate)).get(),
  ])
  const turmas = new Map()
  const eventos = []
  for (const s of planos.docs) if (s.data().status !== 'realizado') eventos.push(await montar('treino', s, db, turmas))
  for (const s of jogos.docs) if (s.data().status === 'scheduled' && !s.data().torneio) eventos.push(await montar('jogo', s, db))
  for (const s of torneios.docs) if (!s.data().encerrado) eventos.push(await montar('torneio', s, db))

  const resultado = []
  for (const ev of eventos) {
    if (!ev.inicio || ev.inicio <= agora || ev.inicio > ate) continue
    const l = ev.dados.lembretes || {}
    const falta = ev.inicio - agora
    let motivo = null
    const novos = {}
    if (falta <= M30 && l.m30 !== ev.chave) { motivo = 'm30'; novos.m30 = ev.chave; novos.h3 = ev.chave }
    else if (falta > M30 && l.h3 !== ev.chave) { motivo = 'h3'; novos.h3 = ev.chave }
    if (!motivo) continue
    // Marca antes de enviar: se duas execuções se cruzarem, a segunda não manda de novo.
    await ev.ref.set({ lembretes: { ...l, avisado: l.avisado || ev.chave, ...novos } }, { merge: true })
    const enviados = await enviar(await destinatarios(ev), mensagem(ev, motivo))
    resultado.push({ tipo: ev.tipo, id: ev.id, motivo, enviados })
  }
  return resultado
}
