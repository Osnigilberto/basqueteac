// Registra (POST) ou remove (DELETE) o token FCM deste aparelho para a pessoa logada.
// Corpo: { token, plataforma: 'android' | 'web' }.
import { quemChamou, salvarDispositivo, removerDispositivo } from '@/lib/notificar'

async function ler(request) {
  const uid = await quemChamou(request)
  if (!uid) return { erro: Response.json({ erro: 'Faça login.' }, { status: 401 }) }
  const b = await request.json().catch(() => ({}))
  const token = typeof b.token === 'string' ? b.token.trim() : ''
  if (!token || token.length > 4096) return { erro: Response.json({ erro: 'Token inválido.' }, { status: 400 }) }
  return { uid, token, plataforma: b.plataforma === 'web' ? 'web' : 'android' }
}

export async function POST(request) {
  const p = await ler(request)
  if (p.erro) return p.erro
  await salvarDispositivo(p.uid, p.token, p.plataforma)
  return Response.json({ ok: true })
}

export async function DELETE(request) {
  const p = await ler(request)
  if (p.erro) return p.erro
  await removerDispositivo(p.uid, p.token)
  return Response.json({ ok: true })
}
