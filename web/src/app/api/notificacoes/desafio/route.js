// Comissão avisa a turma de um desafio novo: "Novo desafio da turma: <nome>".
// Corpo: { categoryId, nome }. Só admin/técnico ativos.
import { quemChamou, membro, ehComissao, enviarParaTurmas } from '@/lib/notificar'

export async function POST(request) {
  const uid = await quemChamou(request)
  if (!uid) return Response.json({ erro: 'Faça login.' }, { status: 401 })
  if (!ehComissao(await membro(uid))) return Response.json({ erro: 'Só a comissão técnica envia avisos.' }, { status: 403 })
  const b = await request.json().catch(() => ({}))
  const cat = String(b.categoryId || '')
  const nome = String(b.nome || '').trim().slice(0, 80)
  if (!cat || !nome) return Response.json({ erro: 'Escolha a turma e o desafio.' }, { status: 400 })
  const enviados = await enviarParaTurmas([cat], {
    titulo: 'Novo desafio da turma',
    corpo: `${nome}: aceite o desafio e marque suas estrelas!`,
    link: '/app/training/challenges',
  })
  return Response.json({ ok: true, enviados })
}
