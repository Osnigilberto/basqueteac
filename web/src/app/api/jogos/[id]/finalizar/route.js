// Encerra o jogo no servidor e avisa os jogadores: "Saiu o resultado do jogo".
// O app chama esta rota ao encerrar; sem internet ele grava status 'finished' direto
// (vale offline) e o aviso não sai. `notificadoEm` evita avisar duas vezes.
import { FieldValue } from 'firebase-admin/firestore'
import { adminDb } from '@/lib/firebaseAdmin'
import { quemChamou, enviar } from '@/lib/notificar'

export async function POST(request, { params }) {
  const uid = await quemChamou(request)
  if (!uid) return Response.json({ erro: 'Faça login.' }, { status: 401 })
  const { id } = await params
  const ref = adminDb().collection('games').doc(id)
  const s = await ref.get()
  if (!s.exists) return Response.json({ erro: 'Jogo não encontrado.' }, { status: 404 })
  const g = s.data()
  const avisar = !g.notificadoEm
  await ref.update({ status: 'finished', updatedAt: FieldValue.serverTimestamp(), ...(avisar ? { notificadoEm: FieldValue.serverTimestamp() } : {}) })
  let enviados = 0
  if (avisar) {
    const a = g.teamA || {}
    const b = g.teamB || {}
    const jogadores = [...new Set([...(a.players || []), ...(b.players || []), ...(g.roster || []).map((r) => (typeof r === 'string' ? r : r?.uid))])]
      .filter((x) => x && x !== uid)
    enviados = await enviar(jogadores, {
      titulo: 'Saiu o resultado do jogo',
      corpo: `${a.name || 'Time A'} ${a.score ?? 0} × ${b.score ?? 0} ${b.name || 'Time B'}`,
      link: `/app/game/${id}`,
    })
  }
  return Response.json({ ok: true, enviados })
}
