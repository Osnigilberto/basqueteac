// Responsável autoriza ou retira o uso de imagem do filho depois do consentimento.
// Corpo: { atletaId, autorizado }. O consentimento só é gravado pelo servidor
// (firestore.rules bloqueia `consent` para o app), por isso passa por aqui.
import { FieldValue } from 'firebase-admin/firestore'
import { adminDb } from '@/lib/firebaseAdmin'
import { ORG_ID } from '@/lib/categories'
import { quemChamou, membro } from '@/lib/notificar'

export async function POST(request) {
  const uid = await quemChamou(request)
  if (!uid) return Response.json({ erro: 'Faça login.' }, { status: 401 })
  const b = await request.json().catch(() => ({}))
  const id = String(b.atletaId || '')
  const autorizado = b.autorizado === true
  const eu = await membro(uid)
  if (!id || eu?.status !== 'ativo' || !eu.roles.includes('responsavel') || !eu.athleteIds.includes(id)) {
    return Response.json({ erro: 'Só o responsável do atleta muda esta autorização.' }, { status: 403 })
  }
  const org = adminDb().collection('organizations').doc(ORG_ID)
  for (const col of ['members', 'athletes']) {
    const ref = org.collection(col).doc(id)
    const s = await ref.get()
    if (!s.exists) continue
    if (!s.data().consent) return Response.json({ erro: 'A autorização do responsável ainda não foi feita.' }, { status: 409 })
    await ref.update({
      'consent.usoDeImagem': autorizado,
      'consent.imagemAlteradaEm': FieldValue.serverTimestamp(),
      'consent.imagemAlteradaPor': uid,
    })
    if (col === 'members') {
      await ref.collection('private').doc('responsavel').set({ usoDeImagem: autorizado, imagemAlteradaEm: FieldValue.serverTimestamp() }, { merge: true })
    }
    return Response.json({ ok: true, usoDeImagem: autorizado })
  }
  return Response.json({ erro: 'Atleta não encontrado.' }, { status: 404 })
}
