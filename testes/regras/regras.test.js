// Testes das regras do Firestore (../../firestore.rules) no emulador.
// Rodar: npm test (precisa de Java 11+; ver README.md).
import { readFileSync } from 'node:fs'
import { after, before, beforeEach, describe, test } from 'node:test'
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing'
import { doc, getDoc, setDoc, updateDoc, deleteDoc, serverTimestamp, Timestamp, collection, getDocs } from 'firebase/firestore'

const ORG = 'organizations/farmers'
let env

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-farmers',
    firestore: { rules: readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8') },
  })
})
after(() => env.cleanup())

// Cenário: admin, técnico do sub14-m, atleta ativo, responsável do atleta "a1", pendente e estranho.
beforeEach(async () => {
  await env.clearFirestore()
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore()
    const m = (uid, roles, extra = {}) => setDoc(doc(db, `${ORG}/members/${uid}`), { name: uid, roles, status: 'ativo', categoryIds: [], athleteIds: [], ...extra })
    await m('admin', ['admin'])
    await m('tec', ['tecnico'], { categoryIds: ['sub14-m'] })
    await m('atleta', ['atleta'], { categoryIds: ['sub14-m'] })
    await m('pai', ['responsavel'], { athleteIds: ['a1'] })
    await m('pend', ['atleta'], { status: 'pendente' })
    await setDoc(doc(db, `${ORG}/athletes/a1`), { name: 'Filho', categoryIds: ['sub14-m'] })
    await setDoc(doc(db, `${ORG}/invites/CODIGO1`), { active: true, categoryId: 'sub14-m', expiresAt: Timestamp.fromMillis(Date.now() + 86400000), uses: 0 })
    await setDoc(doc(db, `${ORG}/plans/p1`), { categoryId: 'sub14-m', date: '2026-12-10' })
    await setDoc(doc(db, `${ORG}/dispositivos/atleta`), { tokens: [{ token: 'x' }] })
    await setDoc(doc(db, 'games/g1'), { createdBy: 'atleta', status: 'live' })
  })
})

const como = (uid) => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).firestore()

describe('membros', () => {
  test('atleta lê o próprio cadastro, não o dos outros', async () => {
    await assertSucceeds(getDoc(doc(como('atleta'), `${ORG}/members/atleta`)))
    await assertFails(getDoc(doc(como('atleta'), `${ORG}/members/tec`)))
  })
  test('responsável lê o cadastro do filho', async () => {
    await assertSucceeds(getDoc(doc(como('pai'), `${ORG}/members/a1`)))
  })
  test('ninguém se promove a admin', async () => {
    await assertFails(updateDoc(doc(como('atleta'), `${ORG}/members/atleta`), { roles: ['admin'] }))
    await assertFails(updateDoc(doc(como('tec'), `${ORG}/members/atleta`), { roles: ['admin'] }))
  })
  test('admin muda funções, mas não grava o consentimento', async () => {
    await assertSucceeds(updateDoc(doc(como('admin'), `${ORG}/members/atleta`), { roles: ['atleta', 'tecnico'] }))
    await assertFails(updateDoc(doc(como('admin'), `${ORG}/members/atleta`), { consent: { usoDeImagem: true } }))
  })
  test('entrada por convite: cria o próprio cadastro como atleta pendente', async () => {
    const novo = { name: 'Novo', email: 'n@x.com', photoURL: '', roles: ['atleta'], status: 'pendente', categoryIds: [], athleteIds: [], suggestedCategoryId: 'sub14-m', inviteCode: 'CODIGO1', createdAt: serverTimestamp() }
    await assertSucceeds(setDoc(doc(como('novo'), `${ORG}/members/novo`), novo))
  })
  test('convite não deixa entrar como admin nem ativo', async () => {
    const base = { name: 'X', email: '', photoURL: '', categoryIds: [], athleteIds: [], suggestedCategoryId: 'sub14-m', inviteCode: 'CODIGO1', createdAt: serverTimestamp() }
    await assertFails(setDoc(doc(como('x'), `${ORG}/members/x`), { ...base, roles: ['admin'], status: 'pendente' }))
    await assertFails(setDoc(doc(como('x'), `${ORG}/members/x`), { ...base, roles: ['atleta'], status: 'ativo' }))
    await assertFails(setDoc(doc(como('x'), `${ORG}/members/x`), { ...base, roles: ['atleta'], status: 'pendente', inviteCode: 'NAOEXISTE' }))
  })
  test('quem usa o convite só soma 1 em uses', async () => {
    await assertSucceeds(updateDoc(doc(como('novo'), `${ORG}/invites/CODIGO1`), { uses: 1 }))
    await assertFails(updateDoc(doc(como('novo'), `${ORG}/invites/CODIGO1`), { active: false }))
  })
})

describe('chamada e planos', () => {
  test('membro ativo lê; pendente e estranho não', async () => {
    await assertSucceeds(getDoc(doc(como('atleta'), `${ORG}/plans/p1`)))
    await assertFails(getDoc(doc(como('pend'), `${ORG}/plans/p1`)))
    await assertFails(getDoc(doc(como('estranho'), `${ORG}/plans/p1`)))
  })
  test('técnico da turma grava chamada e plano; atleta não', async () => {
    const ch = { categoryId: 'sub14-m', date: '2026-12-08', presentes: ['atleta'] }
    await assertSucceeds(setDoc(doc(como('tec'), `${ORG}/attendance/sub14-m_2026-12-08`), ch))
    await assertFails(setDoc(doc(como('atleta'), `${ORG}/attendance/sub14-m_2026-12-08`), ch))
    await assertSucceeds(updateDoc(doc(como('tec'), `${ORG}/plans/p1`), { categoryId: 'sub14-m', status: 'realizado' }))
    await assertFails(updateDoc(doc(como('atleta'), `${ORG}/plans/p1`), { status: 'realizado' }))
  })
  test('técnico não grava chamada de outra turma', async () => {
    await assertFails(setDoc(doc(como('tec'), `${ORG}/attendance/sub17-f_2026-12-08`), { categoryId: 'sub17-f', date: '2026-12-08', presentes: [] }))
  })
})

describe('dados só do servidor', () => {
  test('aparelhos (tokens de aviso) não são lidos nem gravados pelo app', async () => {
    await assertFails(getDoc(doc(como('atleta'), `${ORG}/dispositivos/atleta`)))
    await assertFails(setDoc(doc(como('atleta'), `${ORG}/dispositivos/atleta`), { tokens: [] }))
  })
  test('inscrições: qualquer um cria, só a comissão lê', async () => {
    const i = { nome: 'Ana', nascimento: '2013-05-01', categoryId: 'sub14-f', telefone: '48999990000', consentimento: true, status: 'pendente', origem: 'site', createdAt: serverTimestamp() }
    await assertSucceeds(setDoc(doc(como(null), `${ORG}/inscricoes/i1`), i))
    await assertFails(setDoc(doc(como(null), `${ORG}/inscricoes/i2`), { ...i, extra: 1 }))
    await assertFails(getDocs(collection(como('atleta'), `${ORG}/inscricoes`)))
    await assertSucceeds(getDocs(collection(como('tec'), `${ORG}/inscricoes`)))
  })
})

describe('legado', () => {
  test('treino IA e desafio só com o próprio uid', async () => {
    await assertSucceeds(setDoc(doc(como('atleta'), 'training_sessions/t1'), { uid: 'atleta', mode: 'guiado' }))
    await assertFails(setDoc(doc(como('atleta'), 'training_sessions/t2'), { uid: 'outro' }))
    await assertSucceeds(setDoc(doc(como('atleta'), 'challenge_results/c1'), { uid: 'atleta', stars: 2 }))
    await assertFails(setDoc(doc(como('atleta'), 'challenge_results/c2'), { uid: 'outro', stars: 3 }))
  })
  test('jogo: só quem criou apaga', async () => {
    await assertFails(deleteDoc(doc(como('tec'), 'games/g1')))
    await assertSucceeds(deleteDoc(doc(como('atleta'), 'games/g1')))
  })
})
