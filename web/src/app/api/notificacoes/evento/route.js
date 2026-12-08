// Depois de criar ou editar um treino, jogo ou torneio o app chama esta rota.
// O servidor decide: evento novo → "Treino marcado: amanhã às 19:00"; horário mudou → "remarcado";
// nada mudou → não manda nada. Corpo: { tipo: 'treino'|'jogo'|'torneio', id }.
import { quemChamou, membro, ehComissao } from '@/lib/notificar'
import { anunciar, lerEvento } from '@/lib/eventos'

export async function POST(request) {
  const uid = await quemChamou(request)
  if (!uid) return Response.json({ erro: 'Faça login.' }, { status: 401 })
  const b = await request.json().catch(() => ({}))
  const tipo = String(b.tipo || '')
  const id = String(b.id || '')
  if (!['treino', 'jogo', 'torneio'].includes(tipo) || !id) return Response.json({ erro: 'Evento inválido.' }, { status: 400 })
  const ev = await lerEvento(tipo, id)
  if (!ev) return Response.json({ erro: 'Evento não encontrado.' }, { status: 404 })
  const m = await membro(uid)
  const pode = ehComissao(m) || (tipo !== 'treino' && ev.dados.createdBy === uid && m?.status === 'ativo')
  if (!pode) return Response.json({ erro: 'Sem permissão para avisar.' }, { status: 403 })
  const r = await anunciar(ev, uid)
  return Response.json({ ok: true, ...r })
}
