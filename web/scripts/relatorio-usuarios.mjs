// Relatório SÓ LEITURA de quem já está cadastrado no BasqueteAC (coleção
// `users`), para planejar a importação como membros da Farmers.
// Não escreve nada no Firestore nem no Auth.
//
// Uso (PowerShell, dentro de web/):
//   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\caminho\fora\do\repo\chave.json"
//   node scripts/relatorio-usuarios.mjs

import { readFileSync } from 'node:fs'
import { applicationDefault, initializeApp } from 'firebase-admin/app'
import { getAuth } from 'firebase-admin/auth'
import { getFirestore } from 'firebase-admin/firestore'

const catalog = JSON.parse(
  readFileSync(new URL('../../shared/catalog/categories.json', import.meta.url), 'utf8')
)

if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
  console.error('Defina GOOGLE_APPLICATION_CREDENTIALS com o caminho da chave da conta de serviço.')
  process.exit(1)
}

initializeApp({ credential: applicationDefault(), projectId: 'basqueteac' })
const db = getFirestore()

function idade(birthDate) {
  if (!birthDate) return null
  const d = new Date(birthDate)
  if (Number.isNaN(d.getTime())) return null
  const hoje = new Date()
  let a = hoje.getFullYear() - d.getFullYear()
  const m = hoje.getMonth() - d.getMonth()
  if (m < 0 || (m === 0 && hoje.getDate() < d.getDate())) a--
  return a
}

// Categoria pela idade, usando as faixas do catálogo compartilhado
function faixaPorIdade(a) {
  if (a == null) return '—'
  // faixas estão em ordem crescente e só trazem maxAge (adulto/master sem teto)
  const g = catalog.ageGroups.find((g) => a >= (g.minAge ?? 0) && a <= (g.maxAge ?? Infinity))
  return g ? g.name ?? g.id : '—'
}

function mascararEmail(e) {
  if (!e) return '—'
  const [u, d] = e.split('@')
  return `${u.slice(0, 2)}***@${d}`
}

async function contarPorUsuario(colecao, campos) {
  const snap = await db.collection(colecao).get()
  const cont = new Map()
  for (const doc of snap.docs) {
    const data = doc.data()
    const donos = new Set()
    for (const c of campos) {
      const v = data[c]
      if (typeof v === 'string') donos.add(v)
      else if (Array.isArray(v)) v.forEach((x) => typeof x === 'string' && donos.add(x))
      else if (v && typeof v === 'object') Object.keys(v).forEach((k) => donos.add(k))
    }
    for (const uid of donos) cont.set(uid, (cont.get(uid) ?? 0) + 1)
  }
  return { total: snap.size, cont }
}

const colecoes = (await db.listCollections()).map((c) => c.id)
console.log('Coleções na raiz:', colecoes.join(', '))

const usersSnap = await db.collection('users').get()
const campos = new Map()
for (const d of usersSnap.docs) for (const k of Object.keys(d.data())) campos.set(k, (campos.get(k) ?? 0) + 1)
console.log(`\nusers: ${usersSnap.size} documentos`)
console.log('Campos (quantos docs têm):', [...campos].map(([k, n]) => `${k}=${n}`).join(' '))

const donoCampos = ['userId', 'uid', 'ownerId', 'createdBy', 'playerId', 'players', 'roster']
const extras = {}
for (const c of ['training_sessions', 'challenge_results', 'games']) {
  if (colecoes.includes(c)) extras[c] = await contarPorUsuario(c, donoCampos)
}
for (const [c, { total }] of Object.entries(extras)) console.log(`${c}: ${total} documentos`)

// Contas do Auth (inclui quem entrou mas nunca abriu o painel)
const auth = getAuth()
let authTotal = 0
const authUids = new Set()
let page
do {
  const r = await auth.listUsers(1000, page)
  r.users.forEach((u) => authUids.add(u.uid))
  authTotal += r.users.length
  page = r.pageToken
} while (page)
console.log(`Auth: ${authTotal} contas`)

const linhas = usersSnap.docs.map((d) => {
  const u = d.data()
  const a = idade(u.birthDate)
  return {
    nome: u.name || '(sem nome)',
    email: mascararEmail(u.email),
    idade: a ?? '—',
    menor: a != null && a < 18 ? 'SIM' : a == null ? '?' : '',
    faixa: faixaPorIdade(a),
    cidade: u.city || '—',
    treinos: extras.training_sessions?.cont.get(d.id) ?? 0,
    desafios: extras.challenge_results?.cont.get(d.id) ?? 0,
    jogos: extras.games?.cont.get(d.id) ?? 0,
  }
})
linhas.sort((a, b) => b.treinos + b.desafios + b.jogos - (a.treinos + a.desafios + a.jogos))
console.log('')
console.table(linhas)

const semNasc = linhas.filter((l) => l.idade === '—').length
const menores = linhas.filter((l) => l.menor === 'SIM').length
const semAtividade = linhas.filter((l) => l.treinos + l.desafios + l.jogos === 0).length
const soAuth = [...authUids].filter((uid) => !usersSnap.docs.some((d) => d.id === uid)).length
console.log(
  `\nResumo: ${usersSnap.size} perfis · ${menores} menores · ${semNasc} sem data de nascimento · ` +
    `${semAtividade} sem nenhuma atividade · ${soAuth} contas no Auth sem perfil`
)
