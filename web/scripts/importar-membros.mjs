// Importa quem já usa o BasqueteAC (coleção `users`) como membros PENDENTES
// da Farmers. A aprovação (categoria, funções, autorização de menores) é
// feita depois no app, em Configurações → Membros.
//
// Não altera nem apaga nada em `users`, jogos ou treinos. Quem já é membro
// (ex.: o admin) é pulado. Pode rodar de novo: só cria quem falta.
//
// Uso (PowerShell, dentro de web/):
//   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\caminho\fora\do\repo\chave.json"
//   node scripts/importar-membros.mjs --dry-run   # só mostra o que faria
//   node scripts/importar-membros.mjs

import { readFileSync } from 'node:fs'
import { applicationDefault, initializeApp } from 'firebase-admin/app'
import { FieldValue, getFirestore } from 'firebase-admin/firestore'

const ORG_ID = 'farmers'
const dryRun = process.argv.includes('--dry-run')

const catalog = JSON.parse(
  readFileSync(new URL('../../shared/catalog/categories.json', import.meta.url), 'utf8')
)

if (!process.env.GOOGLE_APPLICATION_CREDENTIALS) {
  console.error('Defina GOOGLE_APPLICATION_CREDENTIALS com o caminho da chave da conta de serviço.')
  process.exit(1)
}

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

// Faixa pela idade (faixas em ordem crescente, adulto/master sem teto).
// O cadastro antigo não tem gênero: a sugestão usa o masculino, que é o
// único naipe ativo hoje; quem aprova pode trocar.
function categoriaSugerida(a) {
  if (a == null) return null
  const g = catalog.ageGroups.find((g) => a >= (g.minAge ?? 0) && a <= (g.maxAge ?? Infinity))
  return g ? `${g.id}-m` : null
}

initializeApp({ credential: applicationDefault(), projectId: 'basqueteac' })
const db = getFirestore()
const membros = db.collection(`organizations/${ORG_ID}/members`)

const [usersSnap, membrosSnap] = await Promise.all([db.collection('users').get(), membros.get()])
const jaMembros = new Set(membrosSnap.docs.map((d) => d.id))

const batch = db.batch()
const linhas = []
for (const doc of usersSnap.docs) {
  if (jaMembros.has(doc.id)) continue
  const u = doc.data()
  const a = idade(u.birthDate)
  const sugestao = categoriaSugerida(a)
  const membro = {
    roles: ['atleta'],
    status: 'pendente',
    origem: 'basqueteac',
    name: (u.name ?? '').trim(),
    nickname: (u.nickname ?? '').trim(),
    email: u.email ?? '',
    photoURL: u.photoURL ?? '',
    birthDate: u.birthDate ?? null,
    // null = sem data de nascimento; quem aprova precisa confirmar a idade
    menor: a == null ? null : a < 18,
    suggestedCategoryId: sugestao,
    categoryIds: [],
    athleteIds: [],
    importedAt: FieldValue.serverTimestamp(),
  }
  linhas.push({ nome: membro.name, idade: a ?? '—', menor: membro.menor ? 'SIM' : '', sugestao: sugestao ?? '—' })
  if (!dryRun) batch.set(membros.doc(doc.id), membro)
}

console.table(linhas)
if (dryRun) {
  console.log(`[dry-run] ${linhas.length} membros pendentes seriam criados (${jaMembros.size} já existem).`)
} else {
  await batch.commit()
  console.log(`${linhas.length} membros pendentes criados (${jaMembros.size} já existiam).`)
}
