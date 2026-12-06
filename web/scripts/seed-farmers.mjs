// Cria (ou completa) a associação Farmers no Firestore, com todas as
// categorias padrão, e torna admin a conta informada.
//
// Uso (PowerShell, dentro de web/):
//   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\caminho\fora\do\repo\chave.json"
//   npm.cmd run seed -- --admin-email voce@exemplo.com [--admin-roles admin,atleta] [--admin-categorias adulto-m]
//   (ou --admin-uid <uid> no lugar do e-mail)
//
// Pode rodar de novo sem medo: não apaga nada e não muda o liga/desliga
// de categorias que já existem.

import { readFileSync } from 'node:fs'
import { applicationDefault, initializeApp } from 'firebase-admin/app'
import { getAuth } from 'firebase-admin/auth'
import { FieldValue, getFirestore } from 'firebase-admin/firestore'

const ORG_ID = 'farmers'
const PROJECT_ID = 'basqueteac'

const catalog = JSON.parse(
  readFileSync(new URL('../../shared/catalog/categories.json', import.meta.url), 'utf8')
)

function arg(name) {
  const i = process.argv.indexOf(`--${name}`)
  return i === -1 ? null : process.argv[i + 1]
}

let adminEmail = arg('admin-email')
const adminUidArg = arg('admin-uid')
// Funções e categorias do admin (ele também pode ser atleta, técnico...)
const adminRoles = (arg('admin-roles') ?? 'admin').split(',').map((r) => r.trim()).filter(Boolean)
const adminCategories = (arg('admin-categorias') ?? '').split(',').map((c) => c.trim()).filter(Boolean)
const dryRun = process.argv.includes('--dry-run')

if (!adminRoles.includes('admin')) adminRoles.unshift('admin')

if (!process.env.GOOGLE_APPLICATION_CREDENTIALS && !dryRun) {
  console.error('Defina GOOGLE_APPLICATION_CREDENTIALS com o caminho da chave da conta de serviço.')
  process.exit(1)
}

function buildCategories() {
  const season = String(new Date().getFullYear())
  const list = []
  catalog.ageGroups.forEach((group, gi) => {
    catalog.genders.forEach((gender, gj) => {
      const id = `${group.id}-${gender.id}`
      list.push({
        id,
        data: {
          name: `${group.name} ${gender.name}`,
          ageGroup: group.id,
          gender: gender.id,
          idade: group.idade,
          maxAge: group.maxAge,
          foco: group.foco,
          dias: 'A definir',
          local: 'A definir',
          order: gi * catalog.genders.length + gj,
          season,
          coachUids: [],
        },
        active: catalog.initiallyActive.includes(id),
      })
    })
  })
  return list
}

async function main() {
  const categories = buildCategories()

  if (dryRun) {
    console.log(`[dry-run] org ${ORG_ID} com ${categories.length} categorias:`)
    for (const c of categories) console.log(`  ${c.active ? 'ON ' : 'off'} ${c.id}  ${c.data.name}`)
    return
  }

  initializeApp({ credential: applicationDefault(), projectId: PROJECT_ID })
  const db = getFirestore()
  const orgRef = db.doc(`organizations/${ORG_ID}`)

  let adminUid = null
  let adminName = ''
  let adminPhoto = ''
  if (adminEmail || adminUidArg) {
    try {
      const u = adminUidArg ? await getAuth().getUser(adminUidArg) : await getAuth().getUserByEmail(adminEmail)
      adminUid = u.uid
      adminEmail = u.email ?? adminEmail
      adminName = u.displayName ?? ''
      adminPhoto = u.photoURL ?? ''
    } catch {
      console.error(`Nenhuma conta com ${adminUidArg ?? adminEmail}. Entre no app com Google uma vez e rode de novo.`)
      process.exit(1)
    }
  }

  const orgSnap = await orgRef.get()
  const batch = db.batch()

  if (!orgSnap.exists) {
    batch.set(orgRef, {
      name: 'Associação Antônio Carlos Farmers',
      shortName: 'Farmers',
      slug: ORG_ID,
      city: 'Antônio Carlos',
      state: 'SC',
      colors: { primary: '#0E3A1E', secondary: '#F3EBDD', accent: '#D7080A' },
      logoURL: '/img/circular.png',
      ownerUid: adminUid,
      plan: 'free',
      createdAt: FieldValue.serverTimestamp(),
    })
  }

  let created = 0
  for (const c of categories) {
    const ref = orgRef.collection('categories').doc(c.id)
    const snap = await ref.get()
    if (snap.exists) {
      // Atualiza textos do catálogo, mas preserva o liga/desliga, dias, local e técnicos
      const { dias, local, coachUids, season, ...catalogFields } = c.data
      batch.set(ref, catalogFields, { merge: true })
    } else {
      batch.set(ref, { ...c.data, active: c.active })
      created++
    }
  }

  if (adminUid) {
    batch.set(
      orgRef.collection('members').doc(adminUid),
      {
        roles: adminRoles,
        status: 'ativo',
        name: adminName,
        photoURL: adminPhoto,
        email: adminEmail,
        categoryIds: adminCategories,
        athleteIds: [],
        joinedAt: FieldValue.serverTimestamp(),
      },
      { merge: true }
    )
  }

  await batch.commit()
  console.log(`Org ${ORG_ID}: ${orgSnap.exists ? 'já existia' : 'criada'}; ${created} categorias novas de ${categories.length}.`)
  if (adminUid) console.log(`Admin: ${adminName} (${adminUid}) · funções ${adminRoles.join('+')} · categorias ${adminCategories.join(',') || '—'}`)
}

main().catch((error) => {
  console.error(error)
  process.exit(1)
})
