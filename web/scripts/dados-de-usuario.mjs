// Levanta (e, com --apagar, apaga) TODOS os dados de pessoas específicas,
// por nome exato do perfil em `users`. Sem --apagar, só lista.
//
// Uso (PowerShell, dentro de web/):
//   $env:GOOGLE_APPLICATION_CREDENTIALS = "C:\caminho\fora\do\repo\chave.json"
//   node scripts/dados-de-usuario.mjs "Nome Um" "Nome Dois"            # inventário
//   node scripts/dados-de-usuario.mjs --apagar "Nome Um" "Nome Dois"   # apaga
//
// O que conta como dado da pessoa:
//   - users/{uid}, organizations/*/members/{uid}, conta no Auth
//   - fotos em Storage: avatars/{uid}/
//   - training_sessions e challenge_results com uid = {uid}
//   - em games: documentos de stats do jogador e o uid nas listas do jogo
//     (o jogo em si é de todos que jogaram e não é apagado)

import { applicationDefault, initializeApp } from 'firebase-admin/app'
import { getAuth } from 'firebase-admin/auth'
import { FieldValue, getFirestore } from 'firebase-admin/firestore'
import { getStorage } from 'firebase-admin/storage'

const apagar = process.argv.includes('--apagar')
const nomes = process.argv.slice(2).filter((a) => !a.startsWith('--'))
if (!nomes.length) {
  console.error('Informe os nomes exatos dos perfis.')
  process.exit(1)
}

initializeApp({ credential: applicationDefault(), projectId: 'basqueteac', storageBucket: 'basqueteac.firebasestorage.app' })
const db = getFirestore()

// Campos de jogo que podem citar o jogador
// (roster = lista de uids; teamA/teamB = { name, score, players: [uid] })
const camposLista = ['players', 'roster', 'playerIds', 'participants', 'teamA.players', 'teamB.players']
const pegar = (data, k) => k.split('.').reduce((o, p) => o?.[p], data)

const usersSnap = await db.collection('users').get()
const alvos = []
for (const nome of nomes) {
  const achados = usersSnap.docs.filter((d) => (d.data().name ?? '').trim().toLowerCase() === nome.trim().toLowerCase())
  if (achados.length !== 1) {
    console.error(`"${nome}": ${achados.length} perfis com esse nome. Nada feito.`)
    process.exit(1)
  }
  alvos.push({ nome: achados[0].data().name.trim(), uid: achados[0].id })
}

const games = await db.collection('games').get()
const orgs = await db.collection('organizations').get()
const bucket = getStorage().bucket()

for (const { nome, uid } of alvos) {
  const plano = []
  plano.push(['users', `users/${uid}`])
  for (const o of orgs.docs) {
    const m = await o.ref.collection('members').doc(uid).get()
    if (m.exists) plano.push(['membro', m.ref.path])
  }
  for (const c of ['training_sessions', 'challenge_results']) {
    const s = await db.collection(c).where('uid', '==', uid).get()
    s.docs.forEach((d) => plano.push([c, d.ref.path]))
  }

  const statsRefs = []
  const listasRefs = []
  let criados = 0
  for (const g of games.docs) {
    const data = g.data()
    if (data.createdBy === uid) criados++
    const stats = await g.ref.collection('stats').get()
    for (const s of stats.docs) {
      const sd = s.data()
      if (s.id === uid || sd.uid === uid || sd.playerId === uid || sd.userId === uid) statsRefs.push(s.ref)
    }
    const campos = camposLista.filter((k) => {
      const v = pegar(data, k)
      return (Array.isArray(v) && v.some((x) => x === uid || x?.uid === uid || x?.id === uid)) || (v && typeof v === 'object' && !Array.isArray(v) && uid in v)
    })
    if (campos.length) listasRefs.push({ ref: g.ref, campos, data })
  }
  statsRefs.forEach((r) => plano.push(['stats de jogo', r.path]))
  listasRefs.forEach((l) => plano.push(['citado no jogo', `${l.ref.path} (${l.campos.join(', ')})`]))

  const [arquivos] = await bucket.getFiles({ prefix: `avatars/${uid}/` })
  arquivos.forEach((f) => plano.push(['foto', f.name]))

  let auth = null
  try {
    auth = await getAuth().getUser(uid)
    plano.push(['login (Auth)', auth.email ?? uid])
  } catch {}

  console.log(`\n== ${nome} (${uid}) ==`)
  const resumo = {}
  plano.forEach(([tipo]) => (resumo[tipo] = (resumo[tipo] ?? 0) + 1))
  console.log(resumo)
  if (criados) console.log(`  (criou ${criados} jogo(s); o jogo fica, só perde o vínculo com essa pessoa)`)

  if (!apagar) continue

  // Apaga de fato
  const lote = db.batch()
  lote.delete(db.doc(`users/${uid}`))
  for (const [tipo, path] of plano) {
    if (['membro', 'training_sessions', 'challenge_results', 'stats de jogo'].includes(tipo)) lote.delete(db.doc(path))
  }
  for (const { ref, campos, data } of listasRefs) {
    const upd = {}
    for (const k of campos) {
      const v = pegar(data, k)
      if (Array.isArray(v)) upd[k] = v.filter((x) => !(x === uid || x?.uid === uid || x?.id === uid))
      else upd[`${k}.${uid}`] = FieldValue.delete()
    }
    lote.update(ref, upd)
  }
  await lote.commit()
  await Promise.all(arquivos.map((f) => f.delete()))
  if (auth) await getAuth().deleteUser(uid)
  console.log('  APAGADO.')
}

if (!apagar) console.log('\nNada foi apagado (rode com --apagar para apagar).')
