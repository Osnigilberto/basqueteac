// Vercel Cron (web/vercel.json), todo dia às 18h de Brasília: "Treino amanhã às 19h"
// para cada turma com plano de treino marcado para amanhã.
// O Vercel manda Authorization: Bearer $CRON_SECRET.
import { adminDb } from '@/lib/firebaseAdmin'
import { ORG_ID } from '@/lib/categories'
import { diaISO, enviarParaTurmas } from '@/lib/notificar'

export async function GET(request) {
  const segredo = process.env.CRON_SECRET
  if (!segredo || request.headers.get('authorization') !== `Bearer ${segredo}`) return new Response('Não autorizado', { status: 401 })
  const db = adminDb()
  const org = db.collection('organizations').doc(ORG_ID)
  const amanha = diaISO(1)
  const planos = await org.collection('plans').where('date', '==', amanha).get()
  const porTurma = new Map()
  planos.docs.forEach((d) => porTurma.set(d.data().categoryId, d.data()))
  const resultado = []
  for (const [cat, plano] of porTurma) {
    if (!cat) continue
    const c = (await org.collection('categories').doc(cat).get()).data() || {}
    const hora = String(c.horario || '').match(/\d{1,2}(:\d{2}|h\d{0,2})?/)?.[0]
    const quando = hora ? `Treino amanhã às ${hora.includes(':') || hora.includes('h') ? hora : `${hora}h`}` : 'Treino amanhã'
    const enviados = await enviarParaTurmas([cat], {
      titulo: quando,
      corpo: [c.name, plano.titulo, c.local && c.local !== 'A definir' ? c.local : ''].filter(Boolean).join(' · '),
      link: '/app/training?aba=time',
    })
    resultado.push({ cat, enviados })
  }
  return Response.json({ amanha, resultado })
}
